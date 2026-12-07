package com.example.triage.ai.runner;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.repository.ModelRepository;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.DefaultApplicationArguments;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain unit test: the runner delegates to a hand-built training service and the model files appear.
 */
class TrainingRunnerTest {

    @TempDir
    Path tmp;

    @Test
    void runTrainsAndWritesTheModelFiles() {
        TriageProperties properties = ModelFixture.properties(tmp.resolve("model"), Datasets.write(tmp.resolve("data")));
        ModelRepository repository = ModelFixture.modelRepository(properties);
        assertThat(repository.exists()).isFalse();

        new TrainingRunner(ModelFixture.trainingService(properties)).run(new DefaultApplicationArguments());

        assertThat(repository.exists()).isTrue();
        assertThat(repository.loadMetrics()).isPresent();
    }
}
