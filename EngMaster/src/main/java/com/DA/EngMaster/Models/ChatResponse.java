package com.DA.EngMaster.Models;

/**
 * Response payload returned after persisting and answering an AI Tutor turn.
 */
public class ChatResponse {
    private String reply;
    private Long conversationId;
    private String title;
    private long updatedAt;
    private ChatConversation.Message userMessage;
    private ChatConversation.Message assistantMessage;
    private int contextTurnsUsed;
    private boolean hasSummary;

    public ChatResponse(String reply) {
        this.reply = reply;
    }

    public ChatResponse(String reply, Long conversationId, String title, long updatedAt,
                        ChatConversation.Message userMessage, ChatConversation.Message assistantMessage,
                        int contextTurnsUsed, boolean hasSummary) {
        this.reply = reply;
        this.conversationId = conversationId;
        this.title = title;
        this.updatedAt = updatedAt;
        this.userMessage = userMessage;
        this.assistantMessage = assistantMessage;
        this.contextTurnsUsed = contextTurnsUsed;
        this.hasSummary = hasSummary;
    }

    public String getReply() {
        return reply;
    }

    public Long getConversationId() {
        return conversationId;
    }

    public String getTitle() {
        return title;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public ChatConversation.Message getUserMessage() {
        return userMessage;
    }

    public ChatConversation.Message getAssistantMessage() {
        return assistantMessage;
    }

    public int getContextTurnsUsed() {
        return contextTurnsUsed;
    }

    public boolean isHasSummary() {
        return hasSummary;
    }
}
