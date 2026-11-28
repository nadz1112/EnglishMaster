package com.DACN1.EngMaster.Models;

import java.util.List;

public class ChatRequest {
    private String message;
    private List<Turn> history;

    public String getMessage() {
        return message;
    }
    public void setMessage(String message) {
        this.message = message;
    }

    public List<Turn> getHistory() {
        return history;
    }

    public void setHistory(List<Turn> history) {
        this.history = history;
    }

    public record Turn(String role, String text) {}
}
