package com.example.eventflow_backend.dto;

import com.example.eventflow_backend.model.EventType;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record CreateEventRequest(

        @NotBlank(message = "Event name is required")
        @Size(
                max = 140,
                message = "Event name cannot exceed 140 characters"
        )
        String name,

        @NotBlank(message = "Description is required")
        @Size(
                max = 50000,
                message = "Description cannot exceed 50000 characters"
        )
        String description,

        /*
         * IMPORTANT:
         * This field now stores only the image URL/path.
         * We no longer store Base64 image data here.
         */
        @Size(
                max = 1000,
                message = "Poster URL cannot exceed 1000 characters"
        )
        String posterUrl,

        @PositiveOrZero(
                message = "Minimum age cannot be negative"
        )
        Integer minimumAge,

        String termsAndConditions,

        @Size(
                max = 80,
                message = "Genre cannot exceed 80 characters"
        )
        String genre,

        @Size(
                max = 80,
                message = "Language cannot exceed 80 characters"
        )
        String language,

        @NotNull(message = "Event date is required")
        @FutureOrPresent(
                message = "Event date cannot be in the past"
        )
        LocalDate date,

        @NotNull(message = "Event time is required")
        LocalTime time,

        @NotBlank(message = "Location is required")
        @Size(
                max = 500,
                message = "Location cannot exceed 500 characters"
        )
        String location,

        @NotNull(message = "Total seats are required")
        @Min(
                value = 1,
                message = "At least 1 seat is required"
        )
        Integer totalSeats,

        @NotNull(message = "Event type is required")
        EventType eventType,

        @PositiveOrZero(
                message = "Ticket price cannot be negative"
        )
        Double ticketPrice,

        @jakarta.validation.constraints.Size(max = 64)
        String timeZone

) {
}