package com.sana.health.exception;

import java.util.Map;

public class AllergyConflictException extends RuntimeException {

    private final Map<String, Object> conflictDetails;

    public AllergyConflictException(String message, Map<String, Object> conflictDetails) {
        super(message);
        this.conflictDetails = conflictDetails;
    }

    public Map<String, Object> getConflictDetails() {
        return conflictDetails;
    }
}
