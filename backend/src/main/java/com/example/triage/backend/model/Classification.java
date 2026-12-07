package com.example.triage.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Answer of ai-service for one text: predicted category, confidence (0..1) and the model version that produced it.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Classification(String category, double confidence, String modelVersion) {

    public static final String UNCLASSIFIED = "UNCLASSIFIED";
    public static final String NO_MODEL = "none";

    /**
     * Placeholder used when ai-service is unreachable or fails, so incidents are still stored.
     */
    public static Classification unclassified() {
        return new Classification(UNCLASSIFIED, 0.0, NO_MODEL);
    }
}
