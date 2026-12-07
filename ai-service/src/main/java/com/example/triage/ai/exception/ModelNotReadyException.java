package com.example.triage.ai.exception;

/**
 * Signals that no trained model is loaded, which the API reports as 503 Service Unavailable.
 */
public class ModelNotReadyException extends RuntimeException {

    public ModelNotReadyException() {
        super("Model is not trained or not loaded");
    }
}
