package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection="events")
public class Event {
    @Id
    private String id;

    private String organizerId;

    private String name;

    private String description;

    private String posterUrl;

    private Integer minimumAge;

    private String termsAndConditions;

    private String genre;

    private String language;

    private LocalDate date;

    private LocalTime time;

    private String timeZone;

    private String location;

    private Integer totalSeats;

    private Integer availableSeats;

    private Integer heldCount;

    private Integer confirmedCount;

    private  EventType eventType;

    private Double tickitPrice;

    private EventStatus status;

    private String slug;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;




}
