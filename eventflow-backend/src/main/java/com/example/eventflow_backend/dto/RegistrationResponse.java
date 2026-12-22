package com.example.eventflow_backend.dto;

public record RegistrationResponse(
        String message,
        String registrationId,
        String eventId,
        String attendeeName,
        String attendeeEmail,
        String status,
        String ticketId,
        boolean emailSent
) {
}
