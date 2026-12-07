package com.example.triage.ai.service;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.model.LabeledExample;
import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.repository.DatasetRepository;
import com.example.triage.ai.repository.ModelRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * Builds the embedding index from the training CSV, evaluates it on the test CSV and saves the model artifact.
 */
@Service
public class TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingService.class);

    private final DatasetRepository datasetRepository;
    private final ModelRepository modelRepository;
    private final EvaluationService evaluationService;
    private final EmbeddingModel embeddingModel;
    private final TriageProperties properties;

    public TrainingService(DatasetRepository datasetRepository, ModelRepository modelRepository,
                           EvaluationService evaluationService, EmbeddingModel embeddingModel,
                           TriageProperties properties) {
        this.datasetRepository = datasetRepository;
        this.modelRepository = modelRepository;
        this.evaluationService = evaluationService;
        this.embeddingModel = embeddingModel;
        this.properties = properties;
    }

    /**
     * Runs the whole training pipeline and returns the metrics that were written to {@code metrics.json}.
     *
     * @throws IllegalStateException if the training set is empty
     */
    public ModelMetrics train() {
        List<LabeledExample> train = datasetRepository.load(Path.of(properties.data().train()));
        if (train.isEmpty()) {
            throw new IllegalStateException("Training set is empty: " + properties.data().train());
        }
        List<Document> documents = train.stream()
                .map(example -> new Document(example.text(), Map.<String, Object>of(KnnClassifier.CATEGORY_KEY, example.category())))
                .toList();
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        store.add(documents);

        List<LabeledExample> test = datasetRepository.load(Path.of(properties.data().test()));
        ModelMetrics metrics = evaluationService.evaluate(store, test, train.size());
        modelRepository.save(store, metrics);
        log.info("Model {} trained: accuracy={}, trainSize={}, testSize={}, k={}, written to {}",
                metrics.modelVersion(), metrics.accuracy(), metrics.trainSize(), metrics.testSize(), metrics.k(),
                modelRepository.directory().toAbsolutePath());
        return metrics;
    }
}
