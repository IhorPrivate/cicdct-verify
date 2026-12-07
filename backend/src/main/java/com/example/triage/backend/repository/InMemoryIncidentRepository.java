package com.example.triage.backend.repository;

import com.example.triage.backend.model.Incident;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Thread-safe in-memory storage; data is lost on restart, which is enough for the demo.
 */
@Repository
public class InMemoryIncidentRepository implements IncidentRepository {

    private final Map<Long, Incident> incidents = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    @Override
    public List<Incident> findAll() {
        return incidents.values().stream()
                .sorted(Comparator.comparingLong(Incident::id).reversed())
                .toList();
    }

    @Override
    public Optional<Incident> findById(long id) {
        return Optional.ofNullable(incidents.get(id));
    }

    @Override
    public Incident save(Incident incident) {
        Incident stored = incident.id() == 0 ? incident.withId(sequence.incrementAndGet()) : incident;
        incidents.put(stored.id(), stored);
        return stored;
    }

    @Override
    public boolean deleteById(long id) {
        return incidents.remove(id) != null;
    }
}
