package com.example.eventflow_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record EventRegistrationRequest(

        @NotBlank(message = "Event ID is required")
        String eventId,

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name cannot exceed 100 characters")
        String attendeeName,

        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 254, message = "Email cannot exceed 254 characters")
        String attendeeEmail,

        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^\\+?[0-9]{10,15}$", message = "Enter a valid phone number")
        String attendeePhone,

        @NotNull(message = "Ticket quantity is required")
        @Min(value = 1, message = "At least one ticket is required")
        Integer ticketQuantity,

        @Valid
        @Size(max = 20, message = "Maximum 20 ticket holders are allowed per request")
        List<TicketHolderRequest> ticketHolders

) {
        public record TicketHolderRequest(
                @NotBlank(message = "Ticket holder name is required")
                @Size(max = 100, message = "Ticket holder name cannot exceed 100 characters")
                String name
        ) {
        }
}
