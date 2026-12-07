package com.example.triage.ai.controller;

import com.example.triage.ai.support.AbstractTrainedModelTest;
import com.example.triage.ai.support.Datasets;
import com.example.triage.ai.support.ModelFixture;
import org.junit.jupiter.api.Test;
import com.example.triage.ai.runner.TrainingRunner;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP test of GET /api/model against a context that loaded a model trained with the fake embedding model.
 */
class ModelControllerTest extends AbstractTrainedModelTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationContext context;

    @Test
    void modelReturnsTheMetricsFields() throws Exception {
        mockMvc.perform(get("/api/model"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.modelVersion", is(ModelFixture.VERSION)))
                .andExpect(jsonPath("$.trainedAt", not(emptyOrNullString())))
                .andExpect(jsonPath("$.accuracy", is(1.0)))
                .andExpect(jsonPath("$.trainSize", is(Datasets.trainExamples().size())))
                .andExpect(jsonPath("$.testSize", is(Datasets.testExamples().size())))
                .andExpect(jsonPath("$.k", is(ModelFixture.K)))
                .andExpect(jsonPath("$.perCategoryAccuracy.DATABASE", is(1.0)))
                .andExpect(jsonPath("$.perCategoryAccuracy.STORAGE", is(1.0)))
                .andExpect(jsonPath("$.perCategoryAccuracy.NETWORK", is(1.0)));
    }

    @Test
    void serveContextHasNoTrainingRunner() {
        assertThat(context.getBeansOfType(TrainingRunner.class)).isEmpty();
    }
}
