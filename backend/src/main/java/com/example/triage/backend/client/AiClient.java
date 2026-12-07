package com.example.triage.backend.client;

import com.example.triage.backend.model.Classification;
import com.example.triage.backend.model.ModelInfo;

import java.util.Optional;

/**
 * Port to ai-service. Implementations never throw: failures become an unclassified result or an empty model info.
 */
public interface AiClient {

    Classification classify(String text);

    Optional<ModelInfo> modelInfo();
}
