package com.DA.EngMaster.Services;

import com.DA.EngMaster.Models.ChatConversation;
import com.DA.EngMaster.Models.ChatRequest;
import com.DA.EngMaster.Models.ChatResponse;
import com.DA.EngMaster.Repository.ChatConversationRepository;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Manages persisted AI Tutor sessions, context windowing, rolling summaries, and Gemini calls.
 */
@Service
public class ChatAIService {

    static final int MAX_RECENT_CONVERSATIONS = 30;
    static final int CONTEXT_WINDOW_TURNS = 12;
    static final int SUMMARIZE_THRESHOLD = 16;
    static final int MAX_MESSAGES_PER_CONVERSATION = 100;
    private static final int MAX_PROMPT_LENGTH = 8000;
    private static final int MAX_HISTORY_TURN_LENGTH = 2000;
    private static final int MAX_TITLE_LENGTH = 120;
    private static final Set<String> VALID_VOTES = Set.of("like", "dislike");

    private final GeminiService geminiService;
    private final ChatConversationRepository repository;
    private final MongoTemplate mongo;

    public record ConversationSummary(Long id, String title, long updatedAt, int messageCount, boolean hasSummary) {
    }

    public record BookmarkedMessage(Long conversationId, String conversationTitle, String messageId, String text, long time) {
    }

    public ChatAIService(GeminiService geminiService, ChatConversationRepository repository, MongoTemplate mongo) {
        this.geminiService = geminiService;
        this.repository = repository;
        this.mongo = mongo;
    }

    /**
     * Backward-compatible single/multi-turn helper without database persistence.
     */
    public String chat(String message, List<ChatRequest.Turn> history) {
        List<GeminiService.Turn> turns = new ArrayList<>();
        if (history != null) {
            for (ChatRequest.Turn turn : history) {
                turns.add(new GeminiService.Turn(toGeminiRole(turn.role()), turn.text()));
            }
        }
        turns.add(new GeminiService.Turn("user", message));
        return geminiService.generateAnswer(turns, null);
    }

    public List<ConversationSummary> listRecent(Long userId, String search) {
        Criteria criteria = Criteria.where("userId").is(userId);
        if (search != null && !search.isBlank()) {
            criteria = criteria.and("title").regex(Pattern.quote(search.strip()), "i");
        }
        Query query = Query.query(criteria)
                .with(Sort.by(Sort.Direction.DESC, "updatedAt", "_id"))
                .limit(MAX_RECENT_CONVERSATIONS);
        query.fields().include("title", "updatedAt", "summary", "messages");
        return mongo.find(query, ChatConversation.class).stream()
                .map(ChatAIService::toSummary)
                .toList();
    }

    public ChatConversation getConversation(Long userId, Long conversationId) {
        return repository.findByIdAndUserId(conversationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
    }

    public ChatResponse sendMessage(Long userId, ChatRequest request) {
        validateChatRequest(request);
        String displayText = request.getMessage() == null ? "" : request.getMessage().strip();
        String attachmentName = cleanOptional(request.getAttachmentName(), 200);
        String attachmentText = request.getAttachmentText() == null ? "" : request.getAttachmentText().strip();
        String promptText = buildPromptText(displayText, attachmentName, attachmentText);
        List<ChatRequest.Turn> legacyHistory = request.getHistory() == null ? List.of() : request.getHistory();

        Date now = new Date();
        ChatConversation conversation;
        boolean isNew = request.getConversationId() == null;
        if (isNew) {
            conversation = new ChatConversation();
            conversation.setUserId(userId);
            conversation.setTitle(deriveTitle(displayText, attachmentName));
            conversation.setCreatedAt(now);
        } else {
            conversation = getConversation(userId, request.getConversationId());
            if (conversation.getMessages().size() >= MAX_MESSAGES_PER_CONVERSATION) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This session has reached the message limit. Please start a new chat.");
            }
        }

        List<GeminiService.Turn> contextTurns = buildContextTurns(conversation, isNew ? legacyHistory : List.of(), promptText);
        String reply = geminiService.generateAnswer(contextTurns, conversation.getSummary());

        long userTime = System.currentTimeMillis();
        long assistantTime = Math.max(userTime, System.currentTimeMillis());
        ChatConversation.Message userMessage = new ChatConversation.Message(
                UUID.randomUUID().toString(),
                "user",
                displayText,
                attachmentName,
                promptText,
                userTime
        );
        ChatConversation.Message assistantMessage = new ChatConversation.Message(
                UUID.randomUUID().toString(),
                "assistant",
                reply,
                null,
                reply,
                assistantTime
        );

        conversation.getMessages().add(userMessage);
        conversation.getMessages().add(assistantMessage);
        conversation.setUpdatedAt(new Date(assistantTime));
        compressOlderTurnsIfNeeded(conversation);
        conversation = repository.save(conversation);

        return new ChatResponse(
                reply,
                conversation.getId(),
                conversation.getTitle(),
                conversation.getUpdatedAt().getTime(),
                userMessage,
                assistantMessage,
                contextTurns.size(),
                conversation.getSummary() != null && !conversation.getSummary().isBlank()
        );
    }

    public ConversationSummary renameConversation(Long userId, Long conversationId, String newTitle) {
        String title = newTitle == null ? "" : newTitle.replaceAll("\\s+", " ").strip();
        if (title.isEmpty() || title.length() > MAX_TITLE_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title must be between 1 and 120 characters.");
        }
        ChatConversation conversation = getConversation(userId, conversationId);
        conversation.setTitle(title);
        conversation.setUpdatedAt(new Date());
        return toSummary(repository.save(conversation));
    }

    public void deleteConversation(Long userId, Long conversationId) {
        if (repository.deleteByIdAndUserId(conversationId, userId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found");
        }
    }

    public ChatConversation.Message updateMessageMeta(Long userId, Long conversationId, String messageId,
                                                      Boolean saved, String vote) {
        String normalizedVote = vote == null || vote.isBlank() ? null : vote.strip();
        if (normalizedVote != null && !VALID_VOTES.contains(normalizedVote)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid vote value.");
        }
        ChatConversation conversation = getConversation(userId, conversationId);
        ChatConversation.Message target = conversation.getMessages().stream()
                .filter(msg -> messageId.equals(msg.getId()))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));
        if (saved != null) {
            target.setSaved(saved);
        }
        if (vote != null) {
            target.setVote(normalizedVote);
        }
        repository.save(conversation);
        return target;
    }

    public List<BookmarkedMessage> listBookmarks(Long userId) {
        Query query = Query.query(Criteria.where("userId").is(userId))
                .with(Sort.by(Sort.Direction.DESC, "updatedAt"))
                .limit(MAX_RECENT_CONVERSATIONS);
        query.fields().include("title", "messages");
        List<BookmarkedMessage> bookmarks = new ArrayList<>();
        for (ChatConversation conversation : mongo.find(query, ChatConversation.class)) {
            for (ChatConversation.Message msg : conversation.getMessages()) {
                if (msg.isSaved()) {
                    bookmarks.add(new BookmarkedMessage(
                            conversation.getId(),
                            conversation.getTitle(),
                            msg.getId(),
                            msg.getText(),
                            msg.getTime()
                    ));
                }
            }
        }
        bookmarks.sort(Comparator.comparingLong(BookmarkedMessage::time).reversed());
        return bookmarks;
    }

    private List<GeminiService.Turn> buildContextTurns(ChatConversation conversation,
                                                       List<ChatRequest.Turn> legacyHistory,
                                                       String latestPromptText) {
        List<GeminiService.Turn> turns = new ArrayList<>();
        List<ChatConversation.Message> stored = conversation.getMessages();
        if (!stored.isEmpty()) {
            int start = Math.max(0, stored.size() - CONTEXT_WINDOW_TURNS);
            for (int i = start; i < stored.size(); i++) {
                ChatConversation.Message msg = stored.get(i);
                String raw = msg.getPromptText() != null ? msg.getPromptText() : msg.getText();
                if (raw == null || raw.isBlank()) continue;
                String clipped = raw.length() > MAX_HISTORY_TURN_LENGTH ? raw.substring(0, MAX_HISTORY_TURN_LENGTH) : raw;
                turns.add(new GeminiService.Turn(toGeminiRole(msg.getRole()), clipped));
            }
        } else if (!legacyHistory.isEmpty()) {
            for (ChatRequest.Turn turn : legacyHistory) {
                turns.add(new GeminiService.Turn(toGeminiRole(turn.role()), turn.text()));
            }
        }
        turns.add(new GeminiService.Turn("user", latestPromptText));
        return turns;
    }

    private void compressOlderTurnsIfNeeded(ChatConversation conversation) {
        List<ChatConversation.Message> all = conversation.getMessages();
        int cutoff = all.size() - CONTEXT_WINDOW_TURNS;
        if (all.size() < SUMMARIZE_THRESHOLD || cutoff <= conversation.getSummarizedCount()) {
            return;
        }
        List<GeminiService.Turn> older = new ArrayList<>();
        for (int i = conversation.getSummarizedCount(); i < cutoff; i++) {
            ChatConversation.Message msg = all.get(i);
            String raw = msg.getPromptText() != null ? msg.getPromptText() : msg.getText();
            if (raw != null && !raw.isBlank()) {
                older.add(new GeminiService.Turn(toGeminiRole(msg.getRole()), raw));
            }
        }
        if (older.isEmpty()) return;
        String updatedSummary = geminiService.summarizeHistory(conversation.getSummary(), older);
        if (updatedSummary != null && !updatedSummary.isBlank()) {
            conversation.setSummary(updatedSummary);
            conversation.setSummarizedCount(cutoff);
        }
    }

    private static ConversationSummary toSummary(ChatConversation conversation) {
        long updated = conversation.getUpdatedAt() != null
                ? conversation.getUpdatedAt().getTime()
                : (conversation.getCreatedAt() != null ? conversation.getCreatedAt().getTime() : 0L);
        return new ConversationSummary(
                conversation.getId(),
                conversation.getTitle(),
                updated,
                conversation.getMessages() == null ? 0 : conversation.getMessages().size(),
                conversation.getSummary() != null && !conversation.getSummary().isBlank()
        );
    }

    public static void validateChatRequest(ChatRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        String displayText = request.getMessage() == null ? "" : request.getMessage().strip();
        String attachmentName = cleanOptional(request.getAttachmentName(), 200);
        String attachmentText = request.getAttachmentText() == null ? "" : request.getAttachmentText().strip();
        String promptText = buildPromptText(displayText, attachmentName, attachmentText);
        if (promptText.isBlank() || promptText.length() > MAX_PROMPT_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message must be between 1 and 8000 characters.");
        }
        List<ChatRequest.Turn> legacyHistory = request.getHistory() == null ? List.of() : request.getHistory();
        if (legacyHistory.size() > 8 || legacyHistory.stream().anyMatch(turn -> turn == null
                || !("user".equals(turn.role()) || "assistant".equals(turn.role()))
                || turn.text() == null || turn.text().length() > MAX_HISTORY_TURN_LENGTH)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private static String toGeminiRole(String role) {
        return "assistant".equals(role) || "model".equals(role) ? "model" : "user";
    }

    private static String buildPromptText(String displayText, String attachmentName, String attachmentText) {
        if (attachmentText.isEmpty()) {
            return displayText;
        }
        String label = attachmentName == null ? "attachment.txt" : attachmentName;
        if (displayText.isEmpty()) {
            return "Attached text (" + label + "):\n" + attachmentText;
        }
        return displayText + "\n\nAttached text (" + label + "):\n" + attachmentText;
    }

    private static String deriveTitle(String displayText, String attachmentName) {
        String source = !displayText.isEmpty() ? displayText : (attachmentName != null ? attachmentName : "New chat");
        String singleLine = source.replaceAll("\\s+", " ").strip();
        return singleLine.length() > 72 ? singleLine.substring(0, 72) : singleLine;
    }

    private static String cleanOptional(String value, int maxLen) {
        if (value == null || value.isBlank()) return null;
        String cleaned = value.strip();
        return cleaned.length() > maxLen ? cleaned.substring(0, maxLen) : cleaned;
    }
}
