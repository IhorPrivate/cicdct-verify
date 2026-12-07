package com.example.triage.ai.model;

/**
 * Classifier answer: the predicted category, its confidence (0..1) and the model version that produced it.
 */
public record Prediction(String category, double confidence, String modelVersion) {
}
