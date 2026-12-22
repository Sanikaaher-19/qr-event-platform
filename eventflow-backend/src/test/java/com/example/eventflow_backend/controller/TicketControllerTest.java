package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.security.CustomUserDetailsService;
import com.example.eventflow_backend.security.JwtService;
import com.example.eventflow_backend.service.QrCodeService;
import com.example.eventflow_backend.service.TicketPdfService;
import com.example.eventflow_backend.service.TicketService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(TicketController.class)
@Import({
        com.example.eventflow_backend.security.SecurityConfig.class,
        com.example.eventflow_backend.exception.ApiResponseAdvice.class
})
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketService ticketService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @MockitoBean
    private QrCodeService qrCodeService;

    @MockitoBean
    private TicketPdfService ticketPdfService;


    // =========================================================
    // CREATE TICKET
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void createTicket_shouldReturn201()
            throws Exception {

        Ticket ticket = new Ticket();

        ticket.setId("ticket123");
        ticket.setQrToken("qr-token-123");


        when(ticketService.createTicket(
                "registration123",
                "attendee@gmail.com"
        )).thenReturn(ticket);


        mockMvc.perform(
                        post("/api/tickets/registration123")
                )
                .andExpect(status().isCreated());
    }


    // =========================================================
    // GET QR CODE
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void getQrCode_shouldReturnPng()
            throws Exception {

        Ticket ticket = new Ticket();

        ticket.setId("ticket123");
        ticket.setQrToken("qr-token");


        when(ticketService.getTicketForAttendee(
                "ticket123",
                "attendee@gmail.com"
        )).thenReturn(ticket);


        byte[] qrImage = new byte[]{
                1, 2, 3
        };


        when(qrCodeService.generateQrCode(
                "qr-token",
                400,
                400
        )).thenReturn(qrImage);


        mockMvc.perform(
                        get("/api/tickets/ticket123/qr")
                )
                .andExpect(status().isOk())
                .andExpect(
                        content().contentType(
                                MediaType.IMAGE_PNG
                        )
                )
                .andExpect(
                        content().bytes(qrImage)
                );
    }


    // =========================================================
    // DOWNLOAD PDF
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void downloadTicketPdf_shouldReturnPdf()
            throws Exception {

        Ticket ticket = new Ticket();

        ticket.setId("ticket123");


        when(ticketService.getTicketForAttendee(
                "ticket123",
                "attendee@gmail.com"
        )).thenReturn(ticket);


        byte[] pdf = new byte[]{
                10, 20, 30
        };


        when(ticketPdfService.generateTicketPdf(
                "ticket123"
        )).thenReturn(pdf);


        mockMvc.perform(
                        get("/api/tickets/ticket123/pdf")
                )
                .andExpect(status().isOk())
                .andExpect(
                        content().contentType(
                                MediaType.APPLICATION_PDF
                        )
                )
                .andExpect(
                        content().bytes(pdf)
                );
    }


    // =========================================================
    // ORGANIZER CANNOT CREATE TICKET
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void createTicket_withOrganizer_shouldReturn403()
            throws Exception {

        mockMvc.perform(
                        post("/api/tickets/registration123")
                )
                .andExpect(status().isForbidden());
    }
}