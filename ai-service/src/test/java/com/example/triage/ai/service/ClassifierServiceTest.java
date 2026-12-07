package com.example.triage.ai.service;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.exception.ModelNotReadyException;
import com.example.triage.ai.model.Prediction;
import com.example.triage.ai.repository.ModelRepository;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests of model loading and prediction with hand-built collaborators and a temp model directory.
 */
class ClassifierServiceTest {

    @TempDir
    Path tmp;

    @Test
    void withoutModelFilesServiceIsNotReadyAndClassifyFails() {
        ClassifierService service = ModelFixture.classifierService(
                ModelFixture.properties(tmp.resolve("empty"), tmp.resolve("train.csv"), tmp.resolve("test.csv")));

        assertThat(service.isReady()).isFalse();
        assertThat(service.metrics()).isEmpty();
        assertThatThrownBy(() -> service.classify("database query slow"))
                .isInstanceOf(ModelNotReadyException.class);
    }

    @Test
    void afterTrainingANewServiceIsReadyClassifiesAndReportsStoredVersion() {
        TriageProperties properties = ModelFixture.trainedInto(tmp);

        ClassifierService service = ModelFixture.classifierService(properties);
        Prediction prediction = service.classify("database query slow replica");

        assertThat(service.isReady()).isTrue();
        assertThat(service.metrics()).isPresent();
        assertThat(prediction.category()).isEqualTo(Datasets.DATABASE);
        assertThat(prediction.confidence()).isBetween(0.0, 1.0).isPositive();
        assertThat(prediction.modelVersion()).isEqualTo(ModelFixture.VERSION);
        assertThat(service.metrics().orElseThrow().modelVersion()).isEqualTo(ModelFixture.VERSION);
    }

    @Test
    void corruptVectorStoreLeavesServiceNotReadyWithoutThrowing() throws Exception {
        TriageProperties properties = ModelFixture.trainedInto(tmp);
        Files.writeString(tmp.resolve("model").resolve(ModelRepository.VECTOR_STORE_FILE), "{ this is not json");

        ClassifierService service = ModelFixture.classifierService(properties);

        assertThat(service.isReady()).isFalse();
        assertThat(service.metrics()).isEmpty();
    }
}
