package com.example.triage.ai.model;

/**
 * Incoming payload of {@code POST /api/classify}: the incident text to classify.
 */
public record ClassifyRequest(String text) {
}
