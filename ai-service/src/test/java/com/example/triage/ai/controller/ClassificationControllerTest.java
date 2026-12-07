package com.example.triage.ai.controller;

import com.example.triage.ai.support.AbstractTrainedModelTest;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.lessThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP tests of POST /api/classify against a context that loaded a model trained with the fake embedding model.
 */
class ClassificationControllerTest extends AbstractTrainedModelTest {

    private static final String CLASSIFY = "/api/classify";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void classifyReturnsCategoryConfidenceAndModelVersion() throws Exception {
        mockMvc.perform(post(CLASSIFY).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"database query slow replica\"}"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.category", is("DATABASE")))
                .andExpect(jsonPath("$.confidence", greaterThan(0.0)))
                .andExpect(jsonPath("$.confidence", lessThanOrEqualTo(1.0)))
                .andExpect(jsonPath("$.modelVersion", is(ModelFixture.VERSION)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"text\":\"   \"}", "{}"})
    void classifyRejectsBlankOrMissingTextWithProblemDetail(String body) throws Exception {
        mockMvc.perform(post(CLASSIFY).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.detail", is("Incident text must not be blank")));
    }
}
