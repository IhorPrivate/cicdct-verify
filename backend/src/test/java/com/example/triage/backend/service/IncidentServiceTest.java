package com.example.triage.backend.service;

import com.example.triage.backend.client.AiClient;
import com.example.triage.backend.exception.IncidentNotFoundException;
import com.example.triage.backend.model.Classification;
import com.example.triage.backend.model.Incident;
import com.example.triage.backend.model.IncidentRequest;
import com.example.triage.backend.repository.InMemoryIncidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests of the business rules: the classifier is mocked, storage is the real in-memory repository.
 */
@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {

    @Mock
    private AiClient aiClient;

    private IncidentService service;

    @BeforeEach
    void setUp() {
        service = new IncidentService(new InMemoryIncidentRepository(), aiClient);
    }

    static Stream<IncidentRequest> invalidRequests() {
        return Stream.of(
                new IncidentRequest(null, "description"),
                new IncidentRequest("", "description"),
                new IncidentRequest("   ", "description"),
                new IncidentRequest("title", null),
                new IncidentRequest("title", ""),
                new IncidentRequest("title", "  \t "));
    }

    @Test
    void createStoresIncidentWithClassifierResult() {
        when(aiClient.classify(anyString())).thenReturn(new Classification("DATABASE", 0.81, "local"));
        Instant before = Instant.now();

        Incident created = service.create(new IncidentRequest("DB down", "Connection pool exhausted"));

        assertThat(created.id()).isPositive();
        assertThat(created.category()).isEqualTo("DATABASE");
        assertThat(created.confidence()).isEqualTo(0.81);
        assertThat(created.modelVersion()).isEqualTo("local");
        assertThat(created.createdAt()).isBetween(before, Instant.now());
        assertThat(service.findById(created.id())).isEqualTo(created);
    }

    @Test
    void createSendsTrimmedTitleAndDescriptionToClassifier() {
        when(aiClient.classify(anyString())).thenReturn(Classification.unclassified());

        service.create(new IncidentRequest("  DB down ", " Pool exhausted  "));

        verify(aiClient).classify("DB down. Pool exhausted");
    }

    @ParameterizedTest
    @MethodSource("invalidRequests")
    void createRejectsBlankOrMissingTitleOrDescription(IncidentRequest request) {
        assertThatThrownBy(() -> service.create(request)).isInstanceOf(IllegalArgumentException.class);
        verify(aiClient, never()).classify(anyString());
    }

    @Test
    void createStoresUnclassifiedIncidentWhenClassifierIsUnavailable() {
        when(aiClient.classify(anyString())).thenReturn(Classification.unclassified());

        Incident created = service.create(new IncidentRequest("Title", "Description"));

        assertThat(created.category()).isEqualTo("UNCLASSIFIED");
        assertThat(created.confidence()).isZero();
        assertThat(created.modelVersion()).isEqualTo("none");
        assertThat(service.findAll()).containsExactly(created);
    }

    @Test
    void findAllReturnsNewestFirst() {
        when(aiClient.classify(anyString())).thenReturn(Classification.unclassified());
        Incident first = service.create(new IncidentRequest("first", "d"));
        Incident second = service.create(new IncidentRequest("second", "d"));
        Incident third = service.create(new IncidentRequest("third", "d"));

        List<Incident> all = service.findAll();

        assertThat(all).containsExactly(third, second, first);
    }

    @Test
    void missingIdThrowsNotFoundOnFindAndDelete() {
        assertThatThrownBy(() -> service.findById(42L))
                .isInstanceOf(IncidentNotFoundException.class)
                .hasMessage("Incident with id 42 not found");
        assertThatThrownBy(() -> service.delete(42L))
                .isInstanceOf(IncidentNotFoundException.class)
                .hasMessage("Incident with id 42 not found");
    }
}
