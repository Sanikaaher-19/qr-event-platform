package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.model.Ticket;

import com.example.eventflow_backend.service.QrCodeService;
import com.example.eventflow_backend.service.TicketPdfService;
import com.example.eventflow_backend.service.TicketService;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.security.core.Authentication;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {


    private final TicketService ticketService;

    private final QrCodeService qrCodeService;

    private final TicketPdfService ticketPdfService;


    // =========================================================
    // CREATE TICKET
    // =========================================================
    // Actual application मध्ये registration नंतर automatic
    // ticket create होईल.
    //
    // हा endpoint testing साठी useful आहे.
    // =========================================================

    @PostMapping("/{registrationId}")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<Ticket> createTicket(

            @PathVariable String registrationId,

            Authentication authentication
    ) {


        String attendeeEmail =
                authentication.getName();


        Ticket ticket =
                ticketService.createTicket(
                        registrationId,
                        attendeeEmail
                );


        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ticket);
    }


    // =========================================================
    // GET QR CODE
    // =========================================================

    @GetMapping("/{ticketId}/qr")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<byte[]> getQrCode(

            @PathVariable String ticketId,

            Authentication authentication
    ) {


        String attendeeEmail =
                authentication.getName();


        // Ownership check

        Ticket ticket =
                ticketService.getTicketForAttendee(
                        ticketId,
                        attendeeEmail
                );


        // Generate QR

        byte[] qrImage =
                qrCodeService.generateQrCode(
                        ticket.getQrToken(),
                        400,
                        400
                );


        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "inline; filename=\"ticket-qr.png\""
                )
                .contentType(
                        MediaType.IMAGE_PNG
                )
                .body(
                        qrImage
                );
    }


    // =========================================================
    // DOWNLOAD PDF
    // =========================================================

    @GetMapping("/{ticketId}/pdf")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<byte[]> downloadTicketPdf(

            @PathVariable String ticketId,

            Authentication authentication
    ) {


        String attendeeEmail =
                authentication.getName();


        // Security check

        ticketService.getTicketForAttendee(
                ticketId,
                attendeeEmail
        );


        // Generate PDF

        byte[] pdf =
                ticketPdfService.generateTicketPdf(
                        ticketId
                );


        return ResponseEntity
                .ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-ticket.pdf\""
                )
                .contentType(
                        MediaType.APPLICATION_PDF
                )
                .body(
                        pdf
                );
    }
}