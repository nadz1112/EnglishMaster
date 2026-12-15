package com.DA.EngMaster.Models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Persisted AI Tutor conversation belonging to a learner or lecturer.
 */
@Document("chat_conversation")
@CompoundIndex(def = "{'userId': 1, 'updatedAt': -1}")
public class ChatConversation {

    @Id
    private Long id;

    @JsonIgnore
    private Long userId;

    private String title;

    private String summary;

    private int summarizedCount;

    private List<Message> messages = new ArrayList<>();

    private Date createdAt;

    private Date updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public int getSummarizedCount() {
        return summarizedCount;
    }

    public void setSummarizedCount(int summarizedCount) {
        this.summarizedCount = summarizedCount;
    }

    public List<Message> getMessages() {
        return messages;
    }

    public void setMessages(List<Message> messages) {
        this.messages = messages == null ? new ArrayList<>() : messages;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * Single user or assistant turn stored inside a {@link ChatConversation}.
     */
    public static class Message {
        private String id;
        private String role;
        private String text;
        private String attachmentName;
        @JsonIgnore
        private String promptText;
        private boolean saved;
        private String vote;
        private long time;

        public Message() {
        }

        public Message(String id, String role, String text, String attachmentName, String promptText, long time) {
            this.id = id;
            this.role = role;
            this.text = text;
            this.attachmentName = attachmentName;
            this.promptText = promptText;
            this.time = time;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }

        public String getAttachmentName() {
            return attachmentName;
        }

        public void setAttachmentName(String attachmentName) {
            this.attachmentName = attachmentName;
        }

        public String getPromptText() {
            return promptText;
        }

        public void setPromptText(String promptText) {
            this.promptText = promptText;
        }

        public boolean isSaved() {
            return saved;
        }

        public void setSaved(boolean saved) {
            this.saved = saved;
        }

        public String getVote() {
            return vote;
        }

        public void setVote(String vote) {
            this.vote = vote;
        }

        public long getTime() {
            return time;
        }

        public void setTime(long time) {
            this.time = time;
        }
    }
}
