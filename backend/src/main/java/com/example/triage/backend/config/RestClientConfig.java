package com.example.triage.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Provides the {@link RestClient.Builder} for ai-service, with connect and read timeouts on its request factory.
 */
@Configuration(proxyBeanMethods = false)
public class RestClientConfig {

    /**
     * Timeouts live here, not in the client, so a test can bind {@code MockRestServiceServer} to its own builder.
     */
    @Bean
    public RestClient.Builder aiRestClientBuilder(AiClientProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeout());
        requestFactory.setReadTimeout(properties.readTimeout());
        return RestClient.builder().requestFactory(requestFactory);
    }
}
