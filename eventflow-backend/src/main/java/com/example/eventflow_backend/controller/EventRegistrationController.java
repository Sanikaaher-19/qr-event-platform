package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.EventRegistrationRequest;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.dto.RegistrationResponse;
import com.example.eventflow_backend.dto.TicketResponse;
import com.example.eventflow_backend.service.EventRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/registrations")
@RequiredArgsConstructor
public class EventRegistrationController {

    private final EventRegistrationService eventRegistrationService;

    @GetMapping("/organizer")
    @PreAuthorize("hasRole('ORGANIZER')")
    public List<Map<String, Object>> getOrganizerRegistrations(Authentication authentication) {
        return eventRegistrationService.getOrganizerRegistrations(authentication.getName());
    }

    // =========================================================
    // ATTENDEE REGISTERS FOR EVENT
    // =========================================================
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ATTENDEE')")
    public RegistrationResponse registerForEvent(

            @Valid @RequestBody EventRegistrationRequest request,

            Authentication authentication
    ) {

        // JWT subject = attendee email
        String attendeeEmail = authentication.getName();

        // Call service
        return eventRegistrationService.registerForEvent(
                request,
                attendeeEmail
        );
    }

    @GetMapping("/my-tickets")
    @PreAuthorize("hasRole('ATTENDEE')")
    public List<TicketResponse> getMyTickets(Authentication authentication) {
        return eventRegistrationService.getTicketsForAttendee(authentication.getName());
    }
}