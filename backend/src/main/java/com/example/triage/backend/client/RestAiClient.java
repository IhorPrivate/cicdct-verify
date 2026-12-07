package com.example.triage.backend.client;

import com.example.triage.backend.config.AiClientProperties;
import com.example.triage.backend.model.Classification;
import com.example.triage.backend.model.ModelInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.Optional;

/**
 * HTTP client for ai-service that degrades gracefully: any failure is logged at WARN and never reaches the caller.
 */
@Component
public class RestAiClient implements AiClient {

    private static final Logger log = LoggerFactory.getLogger(RestAiClient.class);

    private final RestClient restClient;

    public RestAiClient(RestClient.Builder builder, AiClientProperties properties) {
        this.restClient = builder.baseUrl(properties.baseUrl()).build();
    }

    @Override
    public Classification classify(String text) {
        try {
            Classification result = restClient.post()
                    .uri("/api/classify")
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(Map.of("text", text))
                    .retrieve()
                    .body(Classification.class);
            if (result == null || result.category() == null) {
                log.warn("ai-service returned an empty classification; storing incident as {}",
                        Classification.UNCLASSIFIED);
                return Classification.unclassified();
            }
            return result;
        } catch (RuntimeException ex) {
            log.warn("ai-service classification failed; storing incident as {}: {}",
                    Classification.UNCLASSIFIED, ex.toString());
            return Classification.unclassified();
        }
    }

    @Override
    public Optional<ModelInfo> modelInfo() {
        try {
            ModelInfo info = restClient.get()
                    .uri("/api/model")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(ModelInfo.class);
            if (info == null) {
                log.warn("ai-service returned an empty model info");
            }
            return Optional.ofNullable(info);
        } catch (RuntimeException ex) {
            log.warn("ai-service model info unavailable: {}", ex.toString());
            return Optional.empty();
        }
    }
}
