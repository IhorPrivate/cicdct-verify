package com.example.triage.ai.service;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.model.LabeledExample;
import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.model.Prediction;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Measures a trained vector store on held-out examples: overall and per-category accuracy.
 */
@Service
public class EvaluationService {

    private final KnnClassifier classifier;
    private final TriageProperties properties;

    public EvaluationService(KnnClassifier classifier, TriageProperties properties) {
        this.classifier = classifier;
        this.properties = properties;
    }

    /**
     * Classifies every test example and builds the metrics; per-category accuracy is keyed by the true category.
     *
     * @throws IllegalArgumentException if the test set is empty
     */
    public ModelMetrics evaluate(SimpleVectorStore store, List<LabeledExample> test, int trainSize) {
        if (test == null || test.isEmpty()) {
            throw new IllegalArgumentException("Test set must not be empty");
        }
        int k = properties.knn().k();
        String version = properties.model().version();
        Map<String, Integer> totals = new HashMap<>();
        Map<String, Integer> hits = new HashMap<>();
        int correct = 0;
        for (LabeledExample example : test) {
            List<Document> neighbours = store.similaritySearch(
                    SearchRequest.builder().query(example.text()).topK(k).build());
            Prediction prediction = classifier.classify(neighbours, version);
            totals.merge(example.category(), 1, Integer::sum);
            if (example.category().equals(prediction.category())) {
                correct++;
                hits.merge(example.category(), 1, Integer::sum);
            }
        }
        Map<String, Double> perCategory = new TreeMap<>();
        totals.forEach((category, total) ->
                perCategory.put(category, KnnClassifier.round((double) hits.getOrDefault(category, 0) / total)));
        double accuracy = KnnClassifier.round((double) correct / test.size());
        String trainedAt = Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
        return new ModelMetrics(version, trainedAt, accuracy, trainSize, test.size(), k, perCategory);
    }
}
