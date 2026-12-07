package com.example.triage.ai.support;

import com.example.triage.ai.config.TriageProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Spring context with the fake embedding model and a model trained into a temp directory before the context starts.
 * Subclasses share one cached context.
 */
@SpringBootTest(properties = "spring.ai.model.embedding=none")
@AutoConfigureMockMvc
@Import(FakeEmbeddingConfiguration.class)
public abstract class AbstractTrainedModelTest {

    @DynamicPropertySource
    static void trainedModel(DynamicPropertyRegistry registry) throws IOException {
        Path root = Files.createTempDirectory("triage-model-context");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> deleteQuietly(root)));
        TriageProperties trained = ModelFixture.trainedInto(root);
        registry.add("triage.model.dir", () -> trained.model().dir());
        registry.add("triage.model.version", () -> trained.model().version());
        registry.add("triage.data.train", () -> trained.data().train());
        registry.add("triage.data.test", () -> trained.data().test());
        registry.add("triage.knn.k", () -> trained.knn().k());
    }

    static void deleteQuietly(Path root) {
        try (var paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException | UncheckedIOException ex) {
            // best effort cleanup of a temp directory
        }
    }
}
