package com.example.triage.ai.repository;

import com.example.triage.ai.config.TriageProperties;
import com.example.triage.ai.model.ModelMetrics;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * File-system storage of the model artifact: {@code vector-store.json} plus {@code metrics.json} in {@code triage.model.dir}.
 */
@Repository
public class ModelRepository {

    public static final String VECTOR_STORE_FILE = "vector-store.json";
    public static final String METRICS_FILE = "metrics.json";

    private final Path dir;
    private final JsonMapper jsonMapper;

    public ModelRepository(TriageProperties properties, JsonMapper jsonMapper) {
        this.dir = Path.of(properties.model().dir());
        this.jsonMapper = jsonMapper;
    }

    /**
     * Writes both files, creating the model directory when it does not exist yet.
     */
    public void save(SimpleVectorStore store, ModelMetrics metrics) {
        try {
            Files.createDirectories(dir);
        } catch (IOException ex) {
            throw new UncheckedIOException("Cannot create model directory " + dir.toAbsolutePath(), ex);
        }
        store.save(vectorStoreFile());
        jsonMapper.writerWithDefaultPrettyPrinter().writeValue(metricsFile(), metrics);
    }

    public Optional<ModelMetrics> loadMetrics() {
        File file = metricsFile();
        if (!file.isFile()) {
            return Optional.empty();
        }
        return Optional.of(jsonMapper.readValue(file, ModelMetrics.class));
    }

    /**
     * True when both artifact files are present.
     */
    public boolean exists() {
        return vectorStoreFile().isFile() && metricsFile().isFile();
    }

    public File vectorStoreFile() {
        return dir.resolve(VECTOR_STORE_FILE).toFile();
    }

    public File metricsFile() {
        return dir.resolve(METRICS_FILE).toFile();
    }

    public Path directory() {
        return dir;
    }
}
