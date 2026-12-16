package com.DA.EngMaster.Controller;

import com.DA.EngMaster.Models.ChatConversation;
import com.DA.EngMaster.Models.ChatRequest;
import com.DA.EngMaster.Models.ChatResponse;
import com.DA.EngMaster.Models.User;
import com.DA.EngMaster.Services.ChatAIService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * REST endpoints for multi-turn AI Tutor chat sessions, history, and bookmarks.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatAIController {

    private final ChatAIService chatAIService;

    public ChatAIController(ChatAIService chatAIService) {
        this.chatAIService = chatAIService;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request, HttpSession session) {
        User user = requireChatUser(session);
        ChatAIService.validateChatRequest(request);
        try {
            return chatAIService.sendMessage(user.getId(), request);
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI tutor is temporarily unavailable");
        }
    }

    @GetMapping("/conversations")
    public ResponseEntity<List<ChatAIService.ConversationSummary>> listConversations(
            @RequestParam(required = false) String q, HttpSession session) {
        User user = requireChatUser(session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(chatAIService.listRecent(user.getId(), q));
    }

    @GetMapping("/conversations/{id}")
    public ResponseEntity<ChatConversation> getConversation(@PathVariable Long id, HttpSession session) {
        User user = requireChatUser(session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(chatAIService.getConversation(user.getId(), id));
    }

    @PatchMapping("/conversations/{id}")
    public ChatAIService.ConversationSummary renameConversation(@PathVariable Long id,
                                                                @RequestBody TitleRequest body,
                                                                HttpSession session) {
        User user = requireChatUser(session);
        return chatAIService.renameConversation(user.getId(), id, body == null ? null : body.title());
    }

    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<Void> deleteConversation(@PathVariable Long id, HttpSession session) {
        User user = requireChatUser(session);
        chatAIService.deleteConversation(user.getId(), id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/conversations/{id}/messages/{messageId}")
    public ChatConversation.Message updateMessageMeta(@PathVariable Long id,
                                                      @PathVariable String messageId,
                                                      @RequestBody MessageMetaRequest body,
                                                      HttpSession session) {
        User user = requireChatUser(session);
        if (body == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return chatAIService.updateMessageMeta(user.getId(), id, messageId, body.saved(), body.vote());
    }

    @GetMapping("/bookmarks")
    public ResponseEntity<List<ChatAIService.BookmarkedMessage>> listBookmarks(HttpSession session) {
        User user = requireChatUser(session);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(chatAIService.listBookmarks(user.getId()));
    }

    static boolean canAccessChat(User user) {
        return user != null && user.getId() != null
                && ("learner".equalsIgnoreCase(user.getRole()) || "lecturer".equalsIgnoreCase(user.getRole()));
    }

    private static User requireChatUser(HttpSession session) {
        if (!(session.getAttribute("User") instanceof User user) || user.getId() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        if (!canAccessChat(user)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return user;
    }

    public record TitleRequest(String title) {
    }

    public record MessageMetaRequest(Boolean saved, String vote) {
    }
}
