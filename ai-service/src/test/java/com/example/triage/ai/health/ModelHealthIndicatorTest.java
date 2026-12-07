package com.example.triage.ai.health;

import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Plain unit test of the {@code model} health contributor with real services over a temp model directory.
 */
class ModelHealthIndicatorTest {

    @TempDir
    Path tmp;

    @Test
    void isUpWithVersionAndAccuracyWhenReadyAndDownOtherwise() {
        var trained = ModelFixture.trainedInto(tmp.resolve("trained"));
        Health up = new ModelHealthIndicator(ModelFixture.classifierService(trained)).health();

        assertThat(up.getStatus()).isEqualTo(Status.UP);
        assertThat(up.getDetails())
                .containsEntry("modelVersion", ModelFixture.VERSION)
                .containsEntry("accuracy", 1.0);

        var untrained = ModelFixture.properties(tmp.resolve("none"), tmp.resolve("train.csv"), tmp.resolve("test.csv"));
        Health down = new ModelHealthIndicator(ModelFixture.classifierService(untrained)).health();

        assertThat(down.getStatus()).isEqualTo(Status.DOWN);
    }
}
