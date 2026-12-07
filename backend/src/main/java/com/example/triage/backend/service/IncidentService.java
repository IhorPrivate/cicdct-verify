package com.example.triage.backend.service;

import com.example.triage.backend.client.AiClient;
import com.example.triage.backend.exception.IncidentNotFoundException;
import com.example.triage.backend.model.Classification;
import com.example.triage.backend.model.Incident;
import com.example.triage.backend.model.IncidentRequest;
import com.example.triage.backend.repository.IncidentRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Business logic layer: validates requests, asks the classifier for a category and stores the incident.
 */
@Service
public class IncidentService {

    private final IncidentRepository repository;
    private final AiClient aiClient;

    public IncidentService(IncidentRepository repository, AiClient aiClient) {
        this.repository = repository;
        this.aiClient = aiClient;
    }

    public List<Incident> findAll() {
        return repository.findAll();
    }

    public Incident findById(long id) {
        return repository.findById(id).orElseThrow(() -> new IncidentNotFoundException(id));
    }

    public Incident create(IncidentRequest request) {
        validate(request);
        String title = request.title().trim();
        String description = request.description().trim();
        Classification classification = aiClient.classify(title + ". " + description);
        Incident incident = new Incident(0, title, description, classification.category(),
                classification.confidence(), classification.modelVersion(), Instant.now());
        return repository.save(incident);
    }

    public void delete(long id) {
        if (!repository.deleteById(id)) {
            throw new IncidentNotFoundException(id);
        }
    }

    private void validate(IncidentRequest request) {
        if (request == null || request.title() == null || request.title().isBlank()) {
            throw new IllegalArgumentException("Incident title must not be blank");
        }
        if (request.description() == null || request.description().isBlank()) {
            throw new IllegalArgumentException("Incident description must not be blank");
        }
    }
}
