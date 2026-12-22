package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.CheckInRequest;
import com.example.eventflow_backend.model.CheckIn;
import com.example.eventflow_backend.security.CustomUserDetailsService;
import com.example.eventflow_backend.security.JwtService;
import com.example.eventflow_backend.service.CheckInService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(CheckInController.class)
@Import({
        com.example.eventflow_backend.security.SecurityConfig.class,
        com.example.eventflow_backend.exception.ApiResponseAdvice.class
})
class CheckInControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private CheckInService checkInService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;


    // =========================================================
    // SUCCESSFUL CHECK-IN
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void scanTicket_shouldReturn200()
            throws Exception {

        CheckInRequest request =
                new CheckInRequest("qr-token-123");


        CheckIn checkIn = new CheckIn();


        when(checkInService.checkIn(
                any(CheckInRequest.class),
                eq("organizer@gmail.com")
        )).thenReturn(checkIn);


        mockMvc.perform(
                        post("/api/checkins/scan")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk());


        verify(checkInService).checkIn(
                any(CheckInRequest.class),
                eq("organizer@gmail.com")
        );
    }


    // =========================================================
    // ATTENDEE CANNOT SCAN
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void scanTicket_withAttendee_shouldReturn403()
            throws Exception {

        CheckInRequest request =
                new CheckInRequest("qr-token-123");


        mockMvc.perform(
                        post("/api/checkins/scan")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isForbidden());


        verifyNoInteractions(checkInService);
    }
}
