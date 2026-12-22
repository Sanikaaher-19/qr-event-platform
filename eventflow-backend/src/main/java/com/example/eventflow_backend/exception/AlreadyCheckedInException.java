package com.example.eventflow_backend.exception;

public class AlreadyCheckedInException extends DuplicateResourceException {
    public AlreadyCheckedInException(String message) {
        super(message);
    }
}
