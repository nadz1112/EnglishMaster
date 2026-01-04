package com.DACS4.EngMaster.Controller;

import com.DACS4.EngMaster.Models.ChatRequest;
import com.DACS4.EngMaster.Models.ChatResponse;
import com.DACS4.EngMaster.Services.ChatAIService;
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
