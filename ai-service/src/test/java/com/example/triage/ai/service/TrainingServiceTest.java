package com.example.triage.ai.service;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.repository.ModelRepository;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests of the training pipeline with hand-built collaborators and the fake embedding model.
 */
class TrainingServiceTest {

    @TempDir
    Path tmp;

    @Test
    void trainWritesBothFilesAndReturnsMetricsFromPropertiesWithFullAccuracyOnSeparableData() {
        TriageProperties properties = ModelFixture.properties(tmp.resolve("model"), Datasets.write(tmp.resolve("data")));

        ModelMetrics metrics = ModelFixture.trainingService(properties).train();

        assertThat(tmp.resolve("model").resolve(ModelRepository.VECTOR_STORE_FILE)).isRegularFile();
        assertThat(tmp.resolve("model").resolve(ModelRepository.METRICS_FILE)).isRegularFile();
        assertThat(metrics.trainSize()).isEqualTo(Datasets.trainExamples().size());
        assertThat(metrics.testSize()).isEqualTo(Datasets.testExamples().size());
        assertThat(metrics.k()).isEqualTo(ModelFixture.K);
        assertThat(metrics.modelVersion()).isEqualTo(ModelFixture.VERSION);
        assertThat(metrics.accuracy()).isEqualTo(1.0);
        assertThat(ModelFixture.modelRepository(properties).loadMetrics()).contains(metrics);
    }

    @Test
    void trainFailsWhenTrainingDataIsEmptyOrMissingAndWritesNoModel() throws Exception {
        Datasets.DataFiles data = Datasets.write(tmp.resolve("data"));
        Datasets.writeCsv(data.train(), List.of());
        TriageProperties empty = ModelFixture.properties(tmp.resolve("model"), data);

        assertThatThrownBy(() -> ModelFixture.trainingService(empty).train())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Training set is empty");

        Files.delete(data.train());

        assertThatThrownBy(() -> ModelFixture.trainingService(empty).train())
                .isInstanceOf(UncheckedIOException.class);
        assertThat(ModelFixture.modelRepository(empty).exists()).isFalse();
    }
}
