package com.example.triage.ai.support;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Supplies the offline fake as the only {@link EmbeddingModel} bean, so no ONNX model is ever downloaded.
 */
@TestConfiguration(proxyBeanMethods = false)
public class FakeEmbeddingConfiguration {

    @Bean
    EmbeddingModel fakeEmbeddingModel() {
        return new FakeEmbeddingModel();
    }
}
