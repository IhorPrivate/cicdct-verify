package com.example.triage.backend.model;

/**
 * Incoming payload for creating an incident. Kept separate from the entity so clients cannot set id or category.
 */
public record IncidentRequest(String title, String description) {
}
