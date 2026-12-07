package com.example.triage.backend.repository;

import com.example.triage.backend.model.Incident;

import java.util.List;
import java.util.Optional;

/**
 * Storage abstraction for incidents, so the service does not depend on where they are kept.
 */
public interface IncidentRepository {

    /** Returns all incidents, newest first. */
    List<Incident> findAll();

    Optional<Incident> findById(long id);

    /** Stores the incident; an id of 0 means "new" and gets the next id assigned. */
    Incident save(Incident incident);

    boolean deleteById(long id);
}
