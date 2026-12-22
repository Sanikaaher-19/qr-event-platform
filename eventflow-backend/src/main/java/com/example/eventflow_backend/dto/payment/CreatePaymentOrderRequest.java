package com.example.eventflow_backend.dto.payment;

import jakarta.validation.constraints.NotBlank;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreatePaymentOrderRequest {

    @NotBlank(message = "Registration ID is required")
    private String registrationId;

    @NotBlank(message = "Event ID is required")
    private String eventId;

    @NotBlank(message = "Attendee ID is required")
    private String attendeeId;
}