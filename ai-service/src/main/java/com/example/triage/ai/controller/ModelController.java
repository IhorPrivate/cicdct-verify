package com.example.triage.ai.controller;

import com.example.triage.ai.exception.ModelNotReadyException;
import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.service.ClassifierService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint that exposes the metrics of the loaded model.
 */
@RestController
@RequestMapping("/api/model")
public class ModelController {

    private final ClassifierService service;

    public ModelController(ClassifierService service) {
        this.service = service;
    }

    @GetMapping
    public ModelMetrics metrics() {
        return service.metrics().orElseThrow(ModelNotReadyException::new);
    }
}
