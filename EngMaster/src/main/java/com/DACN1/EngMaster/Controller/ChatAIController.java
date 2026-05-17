package com.DACN1.EngMaster.Controller;

import com.DACN1.EngMaster.Models.ChatRequest;
import com.DACN1.EngMaster.Models.ChatResponse;
import com.DACN1.EngMaster.Services.ChatAIService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatAIController {

    private final ChatAIService chatAIService;

    public ChatAIController(ChatAIService chatAIService) {
        this.chatAIService = chatAIService;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        System.out.println(">>> USER MESSAGE: " + request.getMessage());
        String reply = chatAIService.chat(request.getMessage());
        return new ChatResponse(reply);
    }
}
