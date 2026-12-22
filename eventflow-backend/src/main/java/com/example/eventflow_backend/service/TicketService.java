package com.example.eventflow_backend.service;

import com.example.eventflow_backend.exception.DuplicateResourceException;
import com.example.eventflow_backend.exception.ForbiddenException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;

import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.model.TicketStatus;
import com.example.eventflow_backend.model.User;

import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.TicketRepository;
import com.example.eventflow_backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TicketService {

    private final TicketRepository ticketRepository;

    private final RegistrationRepository registrationRepository;

    private final UserRepository userRepository;


    // =========================================================
    // CREATE SINGLE TICKET
    // =========================================================

    public Ticket createTicket(
            String registrationId,
            String attendeeEmail
    ) {

        return createTicket(
                registrationId,
                attendeeEmail,
                null,
                null
        );
    }


    // =========================================================
    // CREATE TICKET
    // =========================================================

    public Ticket createTicket(
            String registrationId,
            String attendeeEmail,
            String holderName,
            String holderPhone
    ) {

        // =====================================================
        // STEP 1
        // FIND ATTENDEE
        // =====================================================

        User attendee =
                userRepository
                        .findByEmail(attendeeEmail)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Attendee not found"
                                        )
                        );


        // =====================================================
        // STEP 2
        // FIND REGISTRATION
        // =====================================================

        Registration registration =
                registrationRepository
                        .findById(registrationId)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Registration not found"
                                        )
                        );


        // =====================================================
        // STEP 3
        // OWNERSHIP CHECK
        // =====================================================

        if (
                !registration
                        .getAttendeeId()
                        .equals(attendee.getId())
        ) {

            throw new ForbiddenException(
                    "You are not allowed to create this ticket"
            );
        }


        // =====================================================
        // STEP 4
        // PAYMENT / REGISTRATION STATUS CHECK
        // =====================================================

        if (
                registration.getStatus()
                        != RegistrationStatus.CONFIRMED
        ) {

            throw new ForbiddenException(
                    "Payment must be completed before creating tickets"
            );
        }


        // =====================================================
        // STEP 5
        // GENERATE TICKET NUMBER
        // =====================================================

        String ticketNumber =
                generateTicketNumber();


        // =====================================================
        // STEP 6
        // GENERATE QR TOKEN
        // =====================================================

        String qrToken =
                generateQrToken();


        // =====================================================
        // STEP 7
        // CREATE TICKET
        // =====================================================

        Ticket ticket =
                Ticket.builder()

                        .registrationId(
                                registration.getId()
                        )

                        .eventId(
                                registration.getEventId()
                        )

                        .ticketTypeId(registration.getTicketTypeId())

                        .priceMinor(registration.getUnitPriceMinor())

                        .currency("INR")

                        .attendeeId(
                                registration.getAttendeeId()
                        )

                        .holderName(
                                normalizeHolderName(
                                        holderName,
                                        registration.getAttendeeName()
                                )
                        )

                        .holderEmail(
                                registration.getAttendeeEmail()
                        )

                        .holderPhone(
                                holderPhone == null
                                        || holderPhone.isBlank()

                                        ? registration
                                        .getAttendeePhone()

                                        : holderPhone.trim()
                        )

                        .ticketNumber(
                                ticketNumber
                        )

                        .qrToken(
                                qrToken
                        )

                        .status(
                                TicketStatus.ACTIVE
                        )

                        .issuedAt(
                                LocalDateTime.now()
                        )

                        .updatedAt(
                                LocalDateTime.now()
                        )

                        .build();


        // =====================================================
        // STEP 8
        // SAVE
        // =====================================================

        return ticketRepository.save(ticket);
    }


    // =========================================================
    // GET TICKET
    // =========================================================

    public Ticket getTicketById(
            String ticketId
    ) {

        return ticketRepository
                .findById(ticketId)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        "Ticket not found"
                                )
                );
    }


    // =========================================================
    // FIND TICKET
    // =========================================================

    public java.util.Optional<Ticket> findByRegistrationId(
            String registrationId
    ) {

        return ticketRepository
                .findByRegistrationId(
                        registrationId
                );
    }


    // =========================================================
    // FIND ALL TICKETS
    // =========================================================

    public java.util.List<Ticket> findAllByRegistrationId(
            String registrationId
    ) {

        return ticketRepository
                .findAllByRegistrationId(
                        registrationId
                );
    }


    // =========================================================
    // GET TICKET FOR ATTENDEE
    // =========================================================

    public Ticket getTicketForAttendee(
            String ticketId,
            String attendeeEmail
    ) {

        User attendee =
                userRepository
                        .findByEmail(attendeeEmail)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Attendee not found"
                                        )
                        );


        Ticket ticket =
                ticketRepository
                        .findById(ticketId)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Ticket not found"
                                        )
                        );


        if (
                !ticket
                        .getAttendeeId()
                        .equals(attendee.getId())
        ) {

            throw new ForbiddenException(
                    "You are not allowed to access this ticket"
            );
        }


        return ticket;
    }


    // =========================================================
    // GENERATE UNIQUE TICKET NUMBER
    // =========================================================

    private String generateTicketNumber() {

        String ticketNumber;

        do {

            ticketNumber =
                    "EVT-"
                            +
                            UUID.randomUUID()
                                    .toString()
                                    .substring(
                                            0,
                                            8
                                    )
                                    .toUpperCase();

        } while (
                ticketRepository
                        .existsByTicketNumber(
                                ticketNumber
                        )
        );


        return ticketNumber;
    }


    // =========================================================
    // GENERATE UNIQUE QR TOKEN
    // =========================================================

    private String generateQrToken() {

        String qrToken;

        do {

            qrToken =
                    UUID.randomUUID()
                            .toString();

        } while (
                ticketRepository
                        .existsByQrToken(
                                qrToken
                        )
        );


        return qrToken;
    }


    // =========================================================
    // HOLDER NAME
    // =========================================================

    private String normalizeHolderName(
            String holderName,
            String fallbackName
    ) {

        if (
                holderName == null
                        ||
                        holderName.isBlank()
        ) {

            return fallbackName;
        }

        return holderName.trim();
    }
}