package com.example.triage.backend.client;

import com.example.triage.backend.config.AiClientProperties;
import com.example.triage.backend.model.Classification;
import com.example.triage.backend.model.ModelInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Integration tests of the HTTP client against a mocked ai-service bound to the RestClient builder (no real network).
 */
class RestAiClientTest {

    private static final String BASE_URL = "http://ai.test";

    private MockRestServiceServer server;
    private RestAiClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new RestAiClient(builder, new AiClientProperties(BASE_URL, null, null));
    }

    @Test
    void classifyPostsTextAndMapsResponse() {
        server.expect(requestTo(BASE_URL + "/api/classify"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json("{\"text\":\"DB down. Pool exhausted\"}"))
                .andRespond(withSuccess(
                        "{\"category\":\"DATABASE\",\"confidence\":0.8123,\"modelVersion\":\"local\"}",
                        MediaType.APPLICATION_JSON));

        Classification result = client.classify("DB down. Pool exhausted");

        assertThat(result).isEqualTo(new Classification("DATABASE", 0.8123, "local"));
        server.verify();
    }

    @Test
    void classifyReturnsUnclassifiedOnServerErrorAndConnectionFailure() {
        server.expect(requestTo(BASE_URL + "/api/classify")).andRespond(withServiceUnavailable());
        assertThat(client.classify("first")).isEqualTo(Classification.unclassified());

        server.expect(requestTo(BASE_URL + "/api/classify")).andRespond(request -> {
            throw new IOException("Connection refused");
        });
        assertThat(client.classify("second")).isEqualTo(Classification.unclassified());

        server.verify();
    }

    @Test
    void modelInfoMapsResponseIgnoringUnknownFieldsAndIsEmptyOnServerError() {
        server.expect(requestTo(BASE_URL + "/api/model"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "{\"modelVersion\":\"local\",\"trainedAt\":\"2026-12-07T10:15:30Z\",\"accuracy\":0.94,"
                                + "\"trainSize\":150,\"testSize\":50,\"k\":5,"
                                + "\"perCategoryAccuracy\":{\"DATABASE\":1.0,\"NETWORK\":0.9}}",
                        MediaType.APPLICATION_JSON));

        Optional<ModelInfo> info = client.modelInfo();

        assertThat(info).contains(new ModelInfo("local", "2026-12-07T10:15:30Z", 0.94, 150, 50));

        server.expect(requestTo(BASE_URL + "/api/model")).andRespond(withServiceUnavailable());
        assertThat(client.modelInfo()).isEmpty();

        server.verify();
    }
}
