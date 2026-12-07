package com.example.triage.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Summary of the model currently served by ai-service; extra fields of its metrics are ignored.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ModelInfo(String modelVersion, String trainedAt, double accuracy, int trainSize, int testSize) {
}
