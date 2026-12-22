package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.EventRegistrationRequest;
import com.example.eventflow_backend.dto.RegistrationResponse;
import com.example.eventflow_backend.security.CustomUserDetailsService;
import com.example.eventflow_backend.security.JwtService;
import com.example.eventflow_backend.service.EventRegistrationService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(EventRegistrationController.class)
@Import({
        com.example.eventflow_backend.security.SecurityConfig.class,
        com.example.eventflow_backend.exception.ApiResponseAdvice.class
})
class EventRegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private EventRegistrationService eventRegistrationService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;


    // =========================================================
    // ORGANIZER REGISTRATIONS
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void getOrganizerRegistrations_shouldReturn200()
            throws Exception {

        when(eventRegistrationService
                .getOrganizerRegistrations(
                        "organizer@gmail.com"
                ))
                .thenReturn(List.of());


        mockMvc.perform(
                        get("/api/registrations/organizer")
                )
                .andExpect(status().isOk());
    }


    // =========================================================
    // MY TICKETS
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void getMyTickets_shouldReturn200()
            throws Exception {

        when(eventRegistrationService
                .getTicketsForAttendee(
                        "attendee@gmail.com"
                ))
                .thenReturn(List.of());


        mockMvc.perform(
                        get("/api/registrations/my-tickets")
                )
                .andExpect(status().isOk());
    }


    // =========================================================
    // ATTENDEE CANNOT ACCESS ORGANIZER API
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void getOrganizerRegistrations_withAttendee_shouldReturn403()
            throws Exception {

        mockMvc.perform(
                        get("/api/registrations/organizer")
                )
                .andExpect(status().isForbidden());
    }


    // =========================================================
    // ORGANIZER CANNOT ACCESS ATTENDEE REGISTRATION
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void registerForEvent_withOrganizer_shouldReturn403()
            throws Exception {

        EventRegistrationRequest request = new EventRegistrationRequest(
                "event123",
                "Organizer User",
                "organizer@gmail.com",
                "+919876543210",
                1,
                List.of(new EventRegistrationRequest.TicketHolderRequest("Organizer User"))
        );

        mockMvc.perform(
                        post("/api/registrations")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(request))
                )
                .andExpect(status().isForbidden());
    }
}