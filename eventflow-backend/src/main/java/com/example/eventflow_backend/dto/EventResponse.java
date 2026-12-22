package com.example.eventflow_backend.dto;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.EventType;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

public record EventResponse (

        String id,
        String name,
        String description,
        String posterUrl,
        Integer minimumAge,
        String termsAndConditions,
        String genre,
        String language,
        LocalDate date,
        LocalTime time,
        String timeZone,
        String location,
        Integer totalSeats,
        Integer availableSeats,
        EventType eventType,
        Double tickitPrice,
        EventStatus status,
        String slug,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
){

}
    

