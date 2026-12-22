package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.EventRegistrationRequest;
import com.example.eventflow_backend.dto.RegistrationResponse;
import com.example.eventflow_backend.dto.TicketResponse;

import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.DuplicateResourceException;
import com.example.eventflow_backend.exception.EventFullException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.EventType;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.model.TicketType;
import com.example.eventflow_backend.model.User;

import com.example.eventflow_backend.repository.CheckInRepository;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EventRegistrationService {

    private final RegistrationRepository registrationRepository;

    private final EventRepository eventRepository;

    private final UserRepository userRepository;

    private final TicketService ticketService;

    private final CheckInRepository checkInRepository;

        private final InventoryService inventoryService;

        private final NotificationJobService notificationJobService;


    // =========================================================
    // ORGANIZER REGISTRATIONS
    // =========================================================

    public List<Map<String, Object>> getOrganizerRegistrations(
            String organizerId
    ) {

        List<String> eventIds =
                eventRepository
                        .findByOrganizerId(organizerId)
                        .stream()
                        .map(Event::getId)
                        .toList();

        if (eventIds.isEmpty()) {
            return List.of();
        }

        Map<String, String> eventNames =
                eventRepository
                        .findAllById(eventIds)
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        Event::getId,
                                        Event::getName
                                )
                        );

        return registrationRepository
                .findByEventIdIn(eventIds)
                .stream()
                .map(
                        registration ->
                                Map.<String, Object>of(
                                        "id",
                                        registration.getId(),

                                        "eventId",
                                        registration.getEventId(),

                                        "eventName",
                                        eventNames.getOrDefault(
                                                registration.getEventId(),
                                                "Event"
                                        ),

                                        "name",
                                        registration.getAttendeeName(),

                                        "email",
                                        registration.getAttendeeEmail(),

                                        "phone",
                                        registration.getAttendeePhone(),

                                        "status",
                                        registration.getStatus(),

                                        "ticketQuantity",
                                        registration.getTicketQuantity() == null
                                                ? 0
                                                : registration.getTicketQuantity(),

                                        "registeredAt",
                                        registration.getRegisteredAt()
                                )
                )
                .toList();
    }


    // =========================================================
    // REGISTER ATTENDEE
    // =========================================================

        @Transactional
        public RegistrationResponse registerForEvent(
            EventRegistrationRequest request,
            String attendeeEmail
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
        // VALIDATE EMAIL
        // =====================================================

        String submittedEmail =
                request.attendeeEmail()
                        .trim()
                        .toLowerCase();

        if (!attendee.getEmail()
                .equalsIgnoreCase(submittedEmail)) {

            throw new BadRequestException(
                    "Use the email address from your attendee account"
            );
        }


        // =====================================================
        // STEP 3
        // FIND EVENT
        // =====================================================

        Event event =
                eventRepository
                        .findById(request.eventId())
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Event not found"
                                        )
                        );


        // =====================================================
        // STEP 4
        // EVENT MUST BE PUBLISHED
        // =====================================================

        if (!EventLifecycle.isRegistrationOpen(event)) {

            throw new BadRequestException(
                    EventLifecycle.hasDatePassed(event)
                            ? "Registration is closed because the event date has passed"
                            : "Registration is not available for this event"
            );
        }


        // =====================================================
        // STEP 5
        // TICKET QUANTITY
        // =====================================================

        int ticketQuantity =
                request.ticketQuantity() == null
                        ? 1
                        : request.ticketQuantity();

        if (ticketQuantity < 1) {

            throw new BadRequestException(
                    "At least one ticket is required"
            );
        }


        // =====================================================
        // STEP 6
        // HOLDER NAMES
        // =====================================================

        List<String> holderNames =
                normalizeHolderNames(
                        request,
                        ticketQuantity
                );


        // =====================================================
        // STEP 7
        // CHECK AVAILABLE SEATS
        // =====================================================

        if (event.getAvailableSeats() == null
                ||
                event.getAvailableSeats()
                        < ticketQuantity) {

            throw new EventFullException(
                    "No seats available for this event"
            );
        }


        // =====================================================
        // STEP 8
        // DUPLICATE REGISTRATION
        // =====================================================

        boolean alreadyRegistered =
                registrationRepository
                        .existsByEventIdAndAttendeeId(
                                event.getId(),
                                attendee.getId()
                        );

        if (alreadyRegistered) {

            throw new DuplicateResourceException(
                    "You are already registered for this event"
            );
        }


        // =====================================================
        // STEP 9
        // CHECK EVENT TYPE
        // =====================================================

        boolean paidEvent =
                event.getEventType()
                        == EventType.PAID;

        // Reserve both counters before creating the registration; the Mongo transaction rolls both back on later failure.
        TicketType ticketType = inventoryService.reserve(event, ticketQuantity, paidEvent);
        LocalDateTime holdExpiresAt = paidEvent ? LocalDateTime.now().plus(Duration.ofMinutes(15)) : null;


        RegistrationStatus status =
                paidEvent
                        ? RegistrationStatus.PENDING
                        : RegistrationStatus.CONFIRMED;


        // =====================================================
        // STEP 10
        // CREATE REGISTRATION
        // =====================================================

        Registration registration =
                Registration.builder()

                        .eventId(
                                event.getId()
                        )

                        .ticketTypeId(ticketType.getId())

                        .unitPriceMinor(ticketType.getPriceMinor())

                        .holdExpiresAt(holdExpiresAt)

                        .attendeeId(
                                attendee.getId()
                        )

                        .attendeeName(
                                request.attendeeName()
                                        .trim()
                        )

                        .attendeeEmail(
                                submittedEmail
                        )

                        .attendeePhone(
                                request.attendeePhone()
                                        .trim()
                        )

                        .ticketQuantity(
                                ticketQuantity
                        )

                        .ticketHolders(
                                holderNames
                        )

                        .status(
                                status
                        )

                        .registeredAt(
                                LocalDateTime.now()
                        )

                        .updatedAt(
                                LocalDateTime.now()
                        )

                        .build();


        Registration savedRegistration =
                registrationRepository.save(
                        registration
                );


        // =====================================================
        // STEP 11
        // PAID EVENT
        //
        // IMPORTANT:
        // NO TICKET CREATED HERE
        // =====================================================

        if (paidEvent) {

            return new RegistrationResponse(

                    "Registration created. Please complete payment to receive your tickets.",

                    savedRegistration.getId(),

                    savedRegistration.getEventId(),

                    savedRegistration.getAttendeeName(),

                    savedRegistration.getAttendeeEmail(),

                    savedRegistration.getStatus().name(),

                    null,

                    false
            );
        }


        // =====================================================
        // STEP 12
        // FREE EVENT
        //
        // CREATE TICKETS IMMEDIATELY
        // =====================================================

        List<Ticket> tickets =
                new ArrayList<>();

        for (String holderName : holderNames) {

            tickets.add(
                    ticketService.createTicket(
                            savedRegistration.getId(),
                            attendeeEmail,
                            holderName,
                            request.attendeePhone().trim()
                    )
            );
        }


        // =====================================================
        // STEP 13
        // SEND EMAIL
        // =====================================================

        notificationJobService.enqueueTicketEmail(savedRegistration);


        // =====================================================
        // STEP 14
        // RESPONSE
        // =====================================================

        return new RegistrationResponse(

                "Registration confirmed. Your QR ticket is available in My Tickets; email delivery is queued.",

                savedRegistration.getId(),

                savedRegistration.getEventId(),

                savedRegistration.getAttendeeName(),

                savedRegistration.getAttendeeEmail(),

                savedRegistration.getStatus().name(),

                tickets.isEmpty()
                        ? null
                        : tickets.get(0).getId(),

                false
        );
    }


    // =========================================================
    // GET ATTENDEE TICKETS
    // =========================================================

    public List<TicketResponse> getTicketsForAttendee(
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


        List<Registration> registrations =
                registrationRepository
                        .findByAttendeeId(
                                attendee.getId()
                        );


        Map<String, String> eventNames =
                eventRepository
                        .findAllById(
                                registrations
                                        .stream()
                                        .map(Registration::getEventId)
                                        .toList()
                        )
                        .stream()
                        .collect(
                                Collectors.toMap(
                                        Event::getId,
                                        Event::getName
                                )
                        );


        return registrations
                .stream()

                .flatMap(
                        registration ->
                                ticketService
                                        .findAllByRegistrationId(
                                                registration.getId()
                                        )
                                        .stream()

                                        .map(
                                                ticket ->
                                                        new TicketResponse(

                                                                ticket.getId(),

                                                                ticket.getEventId(),

                                                                eventNames.getOrDefault(
                                                                        ticket.getEventId(),
                                                                        "Event"
                                                                ),

                                                                ticket.getHolderName()
                                                                        == null
                                                                        ? registration.getAttendeeName()
                                                                        : ticket.getHolderName(),

                                                                ticket.getHolderEmail()
                                                                        == null
                                                                        ? registration.getAttendeeEmail()
                                                                        : ticket.getHolderEmail(),

                                                                ticket.getTicketNumber(),

                                                                ticket.getStatus(),

                                                                ticket.getIssuedAt(),

                                                                checkInRepository
                                                                        .findByTicketId(
                                                                                ticket.getId()
                                                                        )
                                                                        .map(
                                                                                checkIn ->
                                                                                        checkIn.getCheckedInAt()
                                                                        )
                                                                        .orElse(null)
                                                        )
                                        )
                )

                .toList();
    }


    // =========================================================
    // NORMALIZE HOLDER NAMES
    // =========================================================

    private List<String> normalizeHolderNames(
            EventRegistrationRequest request,
            int ticketQuantity
    ) {

        List<String> names =
                new ArrayList<>();

        List<EventRegistrationRequest.TicketHolderRequest> holders =
                request.ticketHolders();


        for (
                int index = 0;
                index < ticketQuantity;
                index++
        ) {

            String holderName =
                    holders != null
                            && index < holders.size()

                            ? holders
                            .get(index)
                            .name()

                            : request.attendeeName();


            if (
                    holderName == null
                            ||
                            holderName.isBlank()
            ) {

                throw new BadRequestException(
                        "Ticket holder name is required"
                );
            }


            names.add(
                    holderName.trim()
            );
        }


        return names;
    }
}