package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.ChatRequest;
import com.DACN1.EngMaster.Models.ChatResponse;
import com.DACN1.EngMaster.Models.User;
import com.DACN1.EngMaster.Services.ChatAIService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class ChatAIController {

    private final ChatAIService chatAIService;

    public ChatAIController(ChatAIService chatAIService) {
        this.chatAIService = chatAIService;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request, HttpSession session) {
        if (!(session.getAttribute("User") instanceof User)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        String message = request.getMessage();
        List<ChatRequest.Turn> history = request.getHistory() == null ? List.of() : request.getHistory();
        if (message == null || message.isBlank() || message.length() > 8000 || history.size() > 8
                || history.stream().anyMatch(turn -> turn == null || !("user".equals(turn.role()) || "assistant".equals(turn.role()))
                        || turn.text() == null || turn.text().length() > 2000)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            return new ChatResponse(chatAIService.chat(message, history));
        } catch (RestClientException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI tutor is temporarily unavailable");
        }
    }
}
