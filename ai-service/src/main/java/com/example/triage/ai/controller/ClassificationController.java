package com.example.triage.ai.controller;

import com.example.triage.ai.model.ClassifyRequest;
import com.example.triage.ai.model.Prediction;
import com.example.triage.ai.service.ClassifierService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint that classifies an incident text. Thin layer: maps HTTP to the service, no rules here.
 */
@RestController
@RequestMapping("/api/classify")
public class ClassificationController {

    private final ClassifierService service;

    public ClassificationController(ClassifierService service) {
        this.service = service;
    }

    @PostMapping
    public Prediction classify(@RequestBody ClassifyRequest request) {
        return service.classify(request.text());
    }
}
