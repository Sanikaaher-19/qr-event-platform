package com.example.eventflow_backend.exception;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.Map;

public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        String requestId,
        Map<String, String> validationErrors
) {
    public ErrorResponse(int status, String error, String message, String path, String requestId) {
        this(LocalDateTime.now(), status, error, message, path, requestId, null);
    }

    public ErrorResponse(
            int status,
            String error,
            String message,
            String path,
            String requestId,
            Map<String, String> validationErrors
    ) {
        this(LocalDateTime.now(), status, error, message, path, requestId, validationErrors);
    }

    @JsonProperty("errors")
    public Map<String, String> errors() {
        return validationErrors;
    }
}
