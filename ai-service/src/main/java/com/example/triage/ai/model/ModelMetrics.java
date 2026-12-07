package com.example.triage.ai.model;

import java.util.Map;

/**
 * Content of {@code metrics.json}; field names are read by external tools, do not rename them.
 */
public record ModelMetrics(String modelVersion, String trainedAt, double accuracy, int trainSize, int testSize,
                           int k, Map<String, Double> perCategoryAccuracy) {
}
