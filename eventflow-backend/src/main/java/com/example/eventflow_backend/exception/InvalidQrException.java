package com.example.eventflow_backend.exception;

public class InvalidQrException extends BadRequestException {
    public InvalidQrException(String message) {
        super(message);
    }
}
