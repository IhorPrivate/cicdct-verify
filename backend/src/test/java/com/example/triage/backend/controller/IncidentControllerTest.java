package com.example.triage.backend.controller;

import com.example.triage.backend.client.AiClient;
import com.example.triage.backend.model.Classification;
import com.example.triage.backend.model.Incident;
import com.example.triage.backend.repository.IncidentRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Component tests of the HTTP layer over the real service and repository; only the AI client is replaced.
 */
@SpringBootTest
@AutoConfigureMockMvc
class IncidentControllerTest {

    private static final String INCIDENTS = "/api/incidents";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private IncidentRepository repository;

    @MockitoBean
    private AiClient aiClient;

    @BeforeEach
    void setUp() {
        for (Incident incident : repository.findAll()) {
            repository.deleteById(incident.id());
        }
        when(aiClient.classify(anyString())).thenReturn(new Classification("DATABASE", 0.81, "local"));
    }

    private static String json(String title, String description) {
        return "{\"title\":\"" + title + "\",\"description\":\"" + description + "\"}";
    }

    private long createIncident(String title) throws Exception {
        String body = mockMvc.perform(post(INCIDENTS).contentType(MediaType.APPLICATION_JSON).content(json(title, "details")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void postCreatesIncidentWithLocationAndContractBody() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(post(INCIDENTS).contentType(MediaType.APPLICATION_JSON)
                        .content(json("  DB down ", "Pool exhausted")))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.title", is("DB down")))
                .andExpect(jsonPath("$.description", is("Pool exhausted")))
                .andExpect(jsonPath("$.category", is("DATABASE")))
                .andExpect(jsonPath("$.confidence", is(0.81)))
                .andExpect(jsonPath("$.modelVersion", is("local")))
                .andExpect(jsonPath("$.createdAt").isString())
                .andReturn().getResponse();

        int id = JsonPath.read(response.getContentAsString(), "$.id");
        assertThat(id).isPositive();
        assertThat(response.getHeader("Location")).endsWith(INCIDENTS + "/" + id);
    }

    @Test
    void postRejectsBlankTitleWithProblemDetail() throws Exception {
        mockMvc.perform(post(INCIDENTS).contentType(MediaType.APPLICATION_JSON).content(json("  ", "details")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.detail", is("Incident title must not be blank")));
    }

    @Test
    void getReturnsListNewestFirstAndSingleIncidentOrProblemWhenMissing() throws Exception {
        long first = createIncident("first");
        createIncident("second");
        long third = createIncident("third");

        mockMvc.perform(get(INCIDENTS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].title", is("third")))
                .andExpect(jsonPath("$[1].title", is("second")))
                .andExpect(jsonPath("$[2].title", is("first")));

        mockMvc.perform(get(INCIDENTS + "/" + first))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is((int) first)))
                .andExpect(jsonPath("$.title", is("first")));

        mockMvc.perform(get(INCIDENTS + "/" + (third + 100)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.detail", is("Incident with id " + (third + 100) + " not found")));
    }

    @Test
    void deleteRemovesIncidentAndMissingIdIsNotFound() throws Exception {
        long id = createIncident("to delete");

        mockMvc.perform(delete(INCIDENTS + "/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get(INCIDENTS + "/" + id)).andExpect(status().isNotFound());
        mockMvc.perform(delete(INCIDENTS + "/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)));
    }
}
