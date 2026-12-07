package com.example.triage.ai.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit test of the contract defaults: binds {@code triage} from an empty property source.
 */
class TriagePropertiesTest {

    @Test
    void defaultsMatchTheContractWhenNothingIsSet() {
        Binder binder = new Binder(new MapConfigurationPropertySource(Map.of()));

        TriageProperties properties = binder.bindOrCreate("triage", TriageProperties.class);

        assertThat(properties.model().dir()).isEqualTo("model");
        assertThat(properties.model().version()).isEqualTo("local");
        assertThat(properties.data().train()).isEqualTo("data/train.csv");
        assertThat(properties.data().test()).isEqualTo("data/test.csv");
        assertThat(properties.knn().k()).isEqualTo(5);
    }
}
