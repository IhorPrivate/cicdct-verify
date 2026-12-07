package com.example.triage.ai.service;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.exception.ModelNotReadyException;
import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.model.Prediction;
import com.example.triage.ai.repository.ModelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Serves predictions from the trained model, which is loaded once when the service is created; never trains.
 */
@Service
public class ClassifierService {

    private static final Logger log = LoggerFactory.getLogger(ClassifierService.class);

    private final KnnClassifier classifier;
    private final int k;
    private final SimpleVectorStore store;   // null when no model is available
    private final ModelMetrics metrics;      // null when no model is available

    public ClassifierService(EmbeddingModel embeddingModel, ModelRepository modelRepository,
                             KnnClassifier classifier, TriageProperties properties) {
        this.classifier = classifier;
        this.k = properties.knn().k();
        SimpleVectorStore loadedStore = null;
        ModelMetrics loadedMetrics = null;
        if (modelRepository.exists()) {
            try {
                SimpleVectorStore candidate = SimpleVectorStore.builder(embeddingModel).build();
                candidate.load(modelRepository.vectorStoreFile());
                loadedMetrics = modelRepository.loadMetrics().orElse(null);
                loadedStore = loadedMetrics == null ? null : candidate;
            } catch (RuntimeException ex) {
                // A broken artifact must not stop the service: it starts and answers 503 until retrained
                log.warn("Cannot load model from {}: {}", modelRepository.directory().toAbsolutePath(), ex.getMessage());
                loadedMetrics = null;
            }
        } else {
            log.warn("No model in {}: classification answers 503 until the model is trained",
                    modelRepository.directory().toAbsolutePath());
        }
        this.store = loadedStore;
        this.metrics = loadedStore == null ? null : loadedMetrics;
        if (this.metrics != null) {
            log.info("Model {} loaded (accuracy {})", metrics.modelVersion(), metrics.accuracy());
        }
    }

    /**
     * Predicts the category of an incident text.
     *
     * @throws IllegalArgumentException if the text is blank
     * @throws ModelNotReadyException   if no model is loaded
     */
    public Prediction classify(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Incident text must not be blank");
        }
        if (!isReady()) {
            throw new ModelNotReadyException();
        }
        List<Document> hits = store.similaritySearch(SearchRequest.builder().query(text.strip()).topK(k).build());
        return classifier.classify(hits, metrics.modelVersion());
    }

    public boolean isReady() {
        return store != null && metrics != null;
    }

    public Optional<ModelMetrics> metrics() {
        return Optional.ofNullable(metrics);
    }
}
