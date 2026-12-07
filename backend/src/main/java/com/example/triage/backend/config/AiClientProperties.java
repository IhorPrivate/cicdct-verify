package com.example.triage.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Connection settings for ai-service ({@code triage.ai.*}); missing values fall back to local defaults.
 */
@ConfigurationProperties(prefix = "triage.ai")
public record AiClientProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {

    public static final String DEFAULT_BASE_URL = "http://localhost:8082";
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(2);
    public static final Duration DEFAULT_READ_TIMEOUT = Duration.ofSeconds(5);

    public AiClientProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = DEFAULT_BASE_URL;
        }
        if (connectTimeout == null) {
            connectTimeout = DEFAULT_CONNECT_TIMEOUT;
        }
        if (readTimeout == null) {
            readTimeout = DEFAULT_READ_TIMEOUT;
        }
    }
}
