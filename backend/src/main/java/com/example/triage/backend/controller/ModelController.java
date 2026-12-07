package com.example.triage.backend.controller;

import com.example.triage.backend.client.AiClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exposes the model currently served by ai-service, or a 503 problem when there is none.
 */
@RestController
@RequestMapping("/api/model")
public class ModelController {

    private final AiClient aiClient;

    public ModelController(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    @GetMapping
    public ResponseEntity<?> getModel() {
        return aiClient.modelInfo()
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.of(ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                        "ai-service is unreachable or has no trained model")).build());
    }
}
