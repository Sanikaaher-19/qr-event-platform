package com.example.eventflow_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CheckInRequest(
        @NotBlank(message = "QR token is required")
        @Size(max = 200, message = "QR token is too long")
        @Pattern(regexp = "^[A-Za-z0-9._:\\-]+$", message = "QR token format is invalid")
        String qrToken
) {
}
