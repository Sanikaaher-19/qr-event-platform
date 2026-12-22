package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "tickets")
public class Ticket {

    @Id
    private String id;

    private String registrationId;

    private String eventId;

    private String ticketTypeId;

    private Long priceMinor;

    private String currency;

    private String attendeeId;

    private String holderName;

    private String holderEmail;

    private String holderPhone;

    @Indexed(unique = true)
    private String ticketNumber;

    @Indexed(unique = true)
    private String qrToken;

    private TicketStatus status;

    private LocalDateTime issuedAt;

    private LocalDateTime updatedAt;
}
