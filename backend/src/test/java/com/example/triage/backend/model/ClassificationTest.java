package com.example.triage.backend.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test of the placeholder classification used when ai-service is unavailable.
 */
class ClassificationTest {

    @Test
    void unclassifiedHasContractValues() {
        Classification result = Classification.unclassified();

        assertThat(result.category()).isEqualTo("UNCLASSIFIED");
        assertThat(result.confidence()).isZero();
        assertThat(result.modelVersion()).isEqualTo("none");
    }
}
