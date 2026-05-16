package com.DACS4.EngMaster.Services;

import org.springframework.stereotype.Service;

@Service
public class ChatAIService {

    private final GeminiService geminiService;

    public ChatAIService(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    public String chat(String message) {
        return geminiService.generateAnswer(message);
    }
}
