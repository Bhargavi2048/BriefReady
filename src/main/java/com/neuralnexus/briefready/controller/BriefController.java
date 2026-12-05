package com.neuralnexus.briefready.controller;

import com.neuralnexus.briefready.dto.*;
import com.neuralnexus.briefready.service.BriefAnalysisService;
import com.neuralnexus.briefready.service.ChatService;
import com.neuralnexus.briefready.service.LlmClientService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class BriefController {

    private final BriefAnalysisService briefAnalysisService;
    private final ChatService chatService;
    private final LlmClientService llmClientService;
    private final int maxRequestLength;

    public BriefController(
            BriefAnalysisService briefAnalysisService,
            ChatService chatService,
            LlmClientService llmClientService,
            @Value("${briefready.limits.max-request-length:5000}") int maxRequestLength
    ) {
        this.briefAnalysisService = briefAnalysisService;
        this.chatService = chatService;
        this.llmClientService = llmClientService;
        this.maxRequestLength = maxRequestLength;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        return ResponseEntity.ok(new HealthResponse(
                "ok",
                llmClientService.isEnabled() ? "llm" : "deterministic",
                llmClientService.getProviderName(),
                llmClientService.getModelName(),
                maxRequestLength
        ));
    }

    @PostMapping("/analyze")
    public ResponseEntity<AnalyzeResponse> analyze(@Valid @RequestBody AnalyzeRequest request) {
        AnalyzeResponse response = briefAnalysisService.analyze(request.getText(), request.getLanguage());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = chatService.reply(request);
        return ResponseEntity.ok(response);
    }
}
