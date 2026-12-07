package com.example.triage.ai.service;

import com.example.triage.ai.model.Prediction;
import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pure k-NN vote: sums similarity scores of the nearest documents per category and picks the highest sum.
 */
@Component
public class KnnClassifier {

    public static final String CATEGORY_KEY = "category";
    static final String UNKNOWN_CATEGORY = "UNKNOWN";

    /**
     * Classifies from search hits; a null score counts as 0, ties go to the category of the higher-ranked hit.
     *
     * @throws IllegalStateException if there are no hits
     */
    public Prediction classify(List<Document> hits, String modelVersion) {
        if (hits == null || hits.isEmpty()) {
            throw new IllegalStateException("No neighbours found: the vector store is empty");
        }
        Map<String, Double> sums = new LinkedHashMap<>(); // keeps hit order, so ties resolve to the nearer neighbour
        double total = 0.0;
        for (Document hit : hits) {
            String category = Objects.toString(hit.getMetadata().get(CATEGORY_KEY), UNKNOWN_CATEGORY);
            double score = hit.getScore() == null ? 0.0 : hit.getScore();
            sums.merge(category, score, Double::sum);
            total += score;
        }
        String winner = null;
        double best = Double.NEGATIVE_INFINITY;
        for (Map.Entry<String, Double> entry : sums.entrySet()) {
            if (entry.getValue() > best) {
                best = entry.getValue();
                winner = entry.getKey();
            }
        }
        double confidence = total > 0.0 ? best / total : 0.0;
        return new Prediction(winner, round(confidence), modelVersion);
    }

    /**
     * Rounds to 4 decimal places, the precision used for confidence and accuracy.
     */
    public static double round(double value) {
        return Math.round(value * 10_000.0) / 10_000.0;
    }
}
