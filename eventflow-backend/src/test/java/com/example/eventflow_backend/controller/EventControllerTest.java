package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.CreateEventRequest;
import com.example.eventflow_backend.dto.EventResponse;
import com.example.eventflow_backend.security.CustomUserDetailsService;
import com.example.eventflow_backend.security.JwtService;
import com.example.eventflow_backend.service.EventService;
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
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(EventController.class)
@Import({
        com.example.eventflow_backend.security.SecurityConfig.class,
        com.example.eventflow_backend.exception.ApiResponseAdvice.class
})
class EventControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;


    // =========================================================
    // GET MY EVENTS
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void getMyEvents_shouldReturn200() throws Exception {

        when(eventService.getMyEvents(
                "organizer@gmail.com"
        )).thenReturn(List.of());


        mockMvc.perform(
                        get("/api/events/my-events")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }


    // =========================================================
    // DASHBOARD STATS
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void getDashboardStats_shouldReturn200()
            throws Exception {

        Map<String, Object> stats = Map.of(
                "totalEvents", 5,
                "totalAttendees", 100
        );


        when(eventService.getDashboardStats(
                "organizer@gmail.com"
        )).thenReturn(stats);


        mockMvc.perform(
                        get("/api/events/my-events/stats")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalEvents").value(5))
                .andExpect(jsonPath("$.data.totalAttendees").value(100));
    }


    // =========================================================
    // GET ORGANIZER EVENT
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void getOrganizerEvent_shouldReturn200()
            throws Exception {

        EventResponse response =
                org.mockito.Mockito.mock(EventResponse.class);


        when(eventService.getOrganizerEvent(
                "event123",
                "organizer@gmail.com"
        )).thenReturn(response);


        mockMvc.perform(
                        get("/api/events/event123")
                )
                .andExpect(status().isOk());
    }


    // =========================================================
    // PUBLIC EVENTS
    // =========================================================

    @Test
    void getPublicEvents_shouldReturn200()
            throws Exception {

        when(eventService.getPublicEvents())
                .thenReturn(List.of());


        mockMvc.perform(
                        get("/api/events/public")
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isArray());
    }


    // =========================================================
    // PUBLIC EVENT BY SLUG
    // =========================================================

    @Test
    void getPublicEvent_shouldReturn200()
            throws Exception {

        EventResponse response =
                org.mockito.Mockito.mock(EventResponse.class);


        when(eventService.getPublicEventBySlug(
                "tech-event"
        )).thenReturn(response);


        mockMvc.perform(
                        get("/api/events/public/tech-event")
                )
                .andExpect(status().isOk());
    }


    // =========================================================
    // PUBLISH EVENT
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void publishEvent_shouldReturn200()
            throws Exception {

        EventResponse response =
                org.mockito.Mockito.mock(EventResponse.class);


        when(eventService.publishEvent(
                "event123",
                "organizer@gmail.com"
        )).thenReturn(response);


        mockMvc.perform(
                        patch("/api/events/event123/publish")
                )
                .andExpect(status().isOk());
    }


    // =========================================================
    // DELETE / CANCEL EVENT
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void cancelEvent_shouldReturn204()
            throws Exception {

        doNothing().when(eventService)
                .cancelEvent(
                        "event123",
                        "organizer@gmail.com"
                );


        mockMvc.perform(
                        delete("/api/events/event123")
                )
                .andExpect(status().isNoContent());


        verify(eventService).cancelEvent(
                "event123",
                "organizer@gmail.com"
        );
    }
}