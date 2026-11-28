package com.DACN1.EngMaster.Services;

import com.DACN1.EngMaster.Models.ChatRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ChatAIService {

    private final GeminiService geminiService;

    public ChatAIService(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    public String chat(String message, List<ChatRequest.Turn> history) {
        if (history.isEmpty()) {
            return geminiService.generateAnswer(message);
        }
        StringBuilder context = new StringBuilder("Earlier turns for context:\n");
        for (ChatRequest.Turn turn : history) {
            context.append("user".equals(turn.role()) ? "Learner: " : "Tutor: ").append(turn.text()).append('\n');
        }
        return geminiService.generateAnswer(context.append("\nLatest learner question:\n").append(message).toString());
    }
}
