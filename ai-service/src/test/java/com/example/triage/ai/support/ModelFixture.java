package com.example.triage.ai.support;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.repository.DatasetRepository;
import com.example.triage.ai.repository.ModelRepository;
import com.example.triage.ai.service.ClassifierService;
import com.example.triage.ai.service.EvaluationService;
import com.example.triage.ai.service.KnnClassifier;
import com.example.triage.ai.service.TrainingService;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;

/**
 * Hand-built collaborators (fake embedding model, no Spring context) shared by the tests.
 */
public final class ModelFixture {

    public static final String VERSION = "test-1";
    public static final int K = 3;

    private ModelFixture() {
    }

    public static TriageProperties properties(Path modelDir, Datasets.DataFiles data) {
        return properties(modelDir, data.train(), data.test());
    }

    public static TriageProperties properties(Path modelDir, Path train, Path test) {
        return new TriageProperties(
                new TriageProperties.Model(modelDir.toString(), VERSION),
                new TriageProperties.Data(train.toString(), test.toString()),
                new TriageProperties.Knn(K));
    }

    public static ModelRepository modelRepository(TriageProperties properties) {
        return new ModelRepository(properties, JsonMapper.builder().build());
    }

    public static TrainingService trainingService(TriageProperties properties) {
        return new TrainingService(new DatasetRepository(), modelRepository(properties),
                new EvaluationService(new KnnClassifier(), properties), new FakeEmbeddingModel(), properties);
    }

    public static ClassifierService classifierService(TriageProperties properties) {
        return new ClassifierService(new FakeEmbeddingModel(), modelRepository(properties),
                new KnnClassifier(), properties);
    }

    /**
     * Writes the small datasets into {@code root/data} and trains a model into {@code root/model}.
     */
    public static TriageProperties trainedInto(Path root) {
        TriageProperties properties = properties(root.resolve("model"), Datasets.write(root.resolve("data")));
        trainingService(properties).train();
        return properties;
    }
}
