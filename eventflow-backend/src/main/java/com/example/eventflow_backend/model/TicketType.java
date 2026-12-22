package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ticketTypes")
@CompoundIndex(name = "event_ticket_type_name_unique", def = "{'eventId': 1, 'name': 1}", unique = true)
public class TicketType {
    @Id
    private String id;

    private String eventId;
    private String name;
    private long priceMinor;
    private int capacity;
    private int availableCount;
    private int heldCount;
    private int confirmedCount;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}