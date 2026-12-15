package com.DA.EngMaster.Models;

import java.util.List;

/**
 * Request payload for sending a message in an existing or new AI Tutor session.
 */
public class ChatRequest {
    private Long conversationId;
    private String message;
    private String attachmentName;
    private String attachmentText;
    private List<Turn> history;

    public Long getConversationId() {
        return conversationId;
    }

    public void setConversationId(Long conversationId) {
        this.conversationId = conversationId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getAttachmentName() {
        return attachmentName;
    }

    public void setAttachmentName(String attachmentName) {
        this.attachmentName = attachmentName;
    }

    public String getAttachmentText() {
        return attachmentText;
    }

    public void setAttachmentText(String attachmentText) {
        this.attachmentText = attachmentText;
    }

    public List<Turn> getHistory() {
        return history;
    }

    public void setHistory(List<Turn> history) {
        this.history = history;
    }

    public record Turn(String role, String text) {
    }
}
