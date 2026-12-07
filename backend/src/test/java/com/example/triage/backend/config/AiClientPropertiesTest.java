package com.example.triage.backend.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test of the defaults applied by the properties record.
 */
class AiClientPropertiesTest {

    @Test
    void nullValuesFallBackToContractDefaults() {
        AiClientProperties properties = new AiClientProperties(null, null, null);

        assertThat(properties.baseUrl()).isEqualTo("http://localhost:8082");
        assertThat(properties.connectTimeout()).isEqualTo(Duration.ofSeconds(2));
        assertThat(properties.readTimeout()).isEqualTo(Duration.ofSeconds(5));
    }
}
