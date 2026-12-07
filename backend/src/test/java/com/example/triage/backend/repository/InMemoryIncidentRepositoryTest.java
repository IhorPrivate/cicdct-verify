package com.example.triage.backend.repository;

import com.example.triage.backend.model.Incident;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit test of the in-memory storage: id assignment, lookup, removal and ordering.
 */
class InMemoryIncidentRepositoryTest {

    private final InMemoryIncidentRepository repository = new InMemoryIncidentRepository();

    private static Incident newIncident(String title) {
        return new Incident(0, title, "description", "DATABASE", 0.8, "local", Instant.parse("2026-12-07T10:15:30Z"));
    }

    @Test
    void savesFindsDeletesAndListsIncidents() {
        Incident first = repository.save(newIncident("first"));
        Incident second = repository.save(newIncident("second"));

        assertThat(first.id()).isPositive();
        assertThat(second.id()).isGreaterThan(first.id());
        assertThat(repository.findById(first.id())).contains(first);
        assertThat(repository.findById(second.id() + 100)).isEmpty();
        assertThat(repository.findAll()).containsExactly(second, first);

        assertThat(repository.deleteById(first.id())).isTrue();
        assertThat(repository.deleteById(first.id())).isFalse();
        assertThat(repository.findById(first.id())).isEmpty();
        assertThat(repository.findAll()).containsExactly(second);
    }
}
