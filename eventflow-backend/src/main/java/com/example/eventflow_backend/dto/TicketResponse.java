package com.example.eventflow_backend.dto;

import com.example.eventflow_backend.model.TicketStatus;

import java.time.LocalDateTime;

public record TicketResponse(
        String id,
        String eventId,
        String eventName,
        String attendeeName,
        String attendeeEmail,
        String ticketNumber,
        TicketStatus status,
        LocalDateTime issuedAt,
        LocalDateTime checkedInAt
) {
}
