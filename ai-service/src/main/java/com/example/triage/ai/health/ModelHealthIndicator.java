package com.example.triage.ai.health;

import com.example.triage.ai.model.ModelMetrics;
import com.example.triage.ai.service.ClassifierService;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Health contributor {@code model}: UP with version and accuracy when a model is loaded, otherwise DOWN.
 */
@Component
public class ModelHealthIndicator implements HealthIndicator {

    private final ClassifierService service;

    public ModelHealthIndicator(ClassifierService service) {
        this.service = service;
    }

    @Override
    public Health health() {
        Optional<ModelMetrics> metrics = service.metrics();
        if (service.isReady() && metrics.isPresent()) {
            return Health.up()
                    .withDetail("modelVersion", metrics.get().modelVersion())
                    .withDetail("accuracy", metrics.get().accuracy())
                    .build();
        }
        return Health.down().withDetail("reason", "Model is not trained or not loaded").build();
    }
}
