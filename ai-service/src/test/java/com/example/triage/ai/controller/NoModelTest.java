package com.example.triage.ai.controller;

import com.example.triage.ai.support.FakeEmbeddingConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP tests of a context that starts with an empty model directory: the API and the health check report 503.
 */
@SpringBootTest(properties = "spring.ai.model.embedding=none")
@AutoConfigureMockMvc
@Import(FakeEmbeddingConfiguration.class)
class NoModelTest {

    @DynamicPropertySource
    static void emptyModelDirectory(DynamicPropertyRegistry registry) throws IOException {
        Path emptyDir = Files.createTempDirectory("triage-no-model");
        emptyDir.toFile().deleteOnExit();
        registry.add("triage.model.dir", emptyDir::toString);
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void classifyModelAndHealthReportServiceUnavailableUntilAModelExists() throws Exception {
        mockMvc.perform(post("/api/classify").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\":\"database query slow\"}"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(503)));

        mockMvc.perform(get("/api/model"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(503)));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status", is("DOWN")))
                .andExpect(jsonPath("$.components.model.status", is("DOWN")));
    }
}
