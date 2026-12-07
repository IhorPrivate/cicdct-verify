package com.example.triage.ai.runner;

import com.example.triage.ai.AiServiceApplication;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.FakeEmbeddingConfiguration;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the application the way {@code main} does in train mode (profile train, no web server, lazy beans)
 * and checks that the runner trained the model during start-up.
 */
class TrainProfileContextTest {

    @TempDir
    Path tmp;

    @Test
    void trainProfileContextRunsTheRunnerAndWritesTheModel() throws Exception {
        Datasets.DataFiles data = Datasets.write(tmp.resolve("data"));
        Path modelDir = tmp.resolve("model");

        // SpringApplication.run() calls all ApplicationRunner beans before it returns, so the files exist afterwards
        try (ConfigurableApplicationContext context = new SpringApplicationBuilder(
                AiServiceApplication.class, FakeEmbeddingConfiguration.class)
                .web(WebApplicationType.NONE)
                .profiles("train")
                .lazyInitialization(true)
                .run("--spring.ai.model.embedding=none",
                        "--triage.model.dir=" + modelDir,
                        "--triage.model.version=" + ModelFixture.VERSION,
                        "--triage.data.train=" + data.train(),
                        "--triage.data.test=" + data.test())) {
            assertThat(context.getBeansOfType(TrainingRunner.class)).hasSize(1);
        }

        assertThat(modelDir.resolve("vector-store.json")).isRegularFile();
        assertThat(modelDir.resolve("metrics.json")).isRegularFile();
        JsonNode metrics = JsonMapper.builder().build().readTree(modelDir.resolve("metrics.json").toFile());
        assertThat(metrics.get("modelVersion").toString()).isEqualTo("\"" + ModelFixture.VERSION + "\"");
    }
}
