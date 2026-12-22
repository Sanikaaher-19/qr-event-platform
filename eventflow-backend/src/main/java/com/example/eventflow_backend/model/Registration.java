package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "registrations")
@CompoundIndex(
        name = "event_attendee_unique",
        def = "{'eventId': 1, 'attendeeId': 1}",
        unique = true
)
public class Registration {

    @Id
    private String id;

    private String eventId;

    private String ticketTypeId;

    private Long unitPriceMinor;

    private LocalDateTime holdExpiresAt;

    private String attendeeId;

    private String attendeeName;

    private String attendeeEmail;

    private String attendeePhone;

    // Number of tickets booked
    private Integer ticketQuantity;

    // Name of every ticket holder
    private List<String> ticketHolders;

    private RegistrationStatus status;

    private LocalDateTime registeredAt;

    private LocalDateTime updatedAt;
}