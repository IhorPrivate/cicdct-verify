package com.example.triage.ai.repository;

import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.FakeEmbeddingModel;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests of the model artifact storage in a temp directory.
 */
class ModelRepositoryTest {

    private static final ModelMetrics METRICS = new ModelMetrics(
            "v1", "2026-12-07T10:15:30Z", 0.94, 150, 50, 5, Map.of("DATABASE", 1.0, "NETWORK", 0.9));

    @TempDir
    Path tmp;

    private Path modelDir;
    private ModelRepository repository;
    private SimpleVectorStore store;

    @BeforeEach
    void setUp() {
        modelDir = tmp.resolve("nested").resolve("model");
        repository = ModelFixture.modelRepository(ModelFixture.properties(modelDir, tmp.resolve("train.csv"), tmp.resolve("test.csv")));
        store = SimpleVectorStore.builder(new FakeEmbeddingModel()).build();
        store.add(List.of(new Document("database query slow", Map.of("category", Datasets.DATABASE))));
    }

    @Test
    void saveCreatesDirectoryAndBothFilesAndLoadMetricsRoundTrips() {
        assertThat(repository.exists()).isFalse();
        assertThat(repository.loadMetrics()).isEmpty();
        assertThat(modelDir).doesNotExist();

        repository.save(store, METRICS);

        assertThat(modelDir).isDirectory();
        assertThat(modelDir.resolve(ModelRepository.VECTOR_STORE_FILE)).isRegularFile();
        assertThat(modelDir.resolve(ModelRepository.METRICS_FILE)).isRegularFile();
        assertThat(repository.exists()).isTrue();
        assertThat(repository.loadMetrics()).isEqualTo(Optional.of(METRICS));
    }

    @Test
    void metricsFileHasExactlyTheContractFieldsAndAccuracyIsANumber() throws Exception {
        repository.save(store, METRICS);

        JsonNode tree = JsonMapper.builder().build().readTree(modelDir.resolve(ModelRepository.METRICS_FILE).toFile());

        assertThat(Set.copyOf(tree.propertyNames())).isEqualTo(Set.of(
                "modelVersion", "trainedAt", "accuracy", "trainSize", "testSize", "k", "perCategoryAccuracy"));
        assertThat(tree.get("accuracy").isNumber()).isTrue();
        assertThat(tree.get("accuracy").doubleValue()).isEqualTo(0.94);
        assertThat(tree.get("trainSize").isNumber()).isTrue();
        assertThat(tree.get("modelVersion").toString()).isEqualTo("\"v1\"");
        assertThat(tree.get("perCategoryAccuracy").isObject()).isTrue();
        assertThat(tree.get("perCategoryAccuracy").get("NETWORK").doubleValue()).isEqualTo(0.9);
        assertThat(Files.size(modelDir.resolve(ModelRepository.VECTOR_STORE_FILE))).isPositive();
    }
}
