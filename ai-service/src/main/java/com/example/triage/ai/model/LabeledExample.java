package com.example.triage.ai.model;

/**
 * One dataset row: an incident text together with its known category.
 */
public record LabeledExample(String category, String text) {
}
