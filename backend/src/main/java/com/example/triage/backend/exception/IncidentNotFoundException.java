package com.example.triage.backend.exception;

/**
 * Thrown when an incident id does not exist; mapped to 404 by {@link GlobalExceptionHandler}.
 */
public class IncidentNotFoundException extends RuntimeException {

    public IncidentNotFoundException(long id) {
        super("Incident with id " + id + " not found");
    }
}
