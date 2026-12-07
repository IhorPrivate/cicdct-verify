package com.example.triage.backend.controller;

import com.example.triage.backend.client.AiClient;
import com.example.triage.backend.model.ModelInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Component tests of GET /api/model with the AI client replaced by a mock.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ModelControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AiClient aiClient;

    @Test
    void returnsModelInfoWithFiveFields() throws Exception {
        when(aiClient.modelInfo()).thenReturn(Optional.of(new ModelInfo("local", "2026-12-07T10:15:30Z", 0.94, 150, 50)));

        mockMvc.perform(get("/api/model"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelVersion", is("local")))
                .andExpect(jsonPath("$.trainedAt", is("2026-12-07T10:15:30Z")))
                .andExpect(jsonPath("$.accuracy", is(0.94)))
                .andExpect(jsonPath("$.trainSize", is(150)))
                .andExpect(jsonPath("$.testSize", is(50)));
    }

    @Test
    void returnsServiceUnavailableProblemWhenNoModel() throws Exception {
        when(aiClient.modelInfo()).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/model"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(503)))
                .andExpect(jsonPath("$.detail", is("ai-service is unreachable or has no trained model")));
    }
}
