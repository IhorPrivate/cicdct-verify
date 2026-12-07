package com.example.triage.backend.model;

import java.time.Instant;

/**
 * Stored incident together with the category the classifier gave it. Immutable; use withId to assign an id.
 */
public record Incident(long id, String title, String description, String category, double confidence,
                       String modelVersion, Instant createdAt) {

    public Incident withId(long newId) {
        return new Incident(newId, title, description, category, confidence, modelVersion, createdAt);
    }
}
