package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.EventRegistrationRequest;
import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.DuplicateResourceException;
import com.example.eventflow_backend.exception.EventFullException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.model.TicketType;
import com.example.eventflow_backend.model.User;
import com.example.eventflow_backend.repository.CheckInRepository;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventRegistrationServiceTest {

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TicketService ticketService;

    @Mock
    private TicketDeliveryService ticketDeliveryService;

    @Mock
    private CheckInRepository checkInRepository;

        @Mock
        private InventoryService inventoryService;

        @Mock
        private NotificationJobService notificationJobService;

    @InjectMocks
    private EventRegistrationService registrationService;


    // =========================================================
    // 1. ATTENDEE NOT FOUND
    // =========================================================

    @Test
    void registerForEvent_shouldThrowException_whenAttendeeNotFound() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(userRepository.findByEmail(
                "attendee@gmail.com"
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> registrationService.registerForEvent(
                        request,
                        "attendee@gmail.com"
                )
        );
    }


    // =========================================================
    // 2. WRONG EMAIL
    // =========================================================

    @Test
    void registerForEvent_shouldThrowException_whenEmailDoesNotMatchAccount() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(request.attendeeEmail())
                .thenReturn("another@gmail.com");

        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("real@gmail.com");

        when(userRepository.findByEmail(
                "logged@gmail.com"
        )).thenReturn(Optional.of(attendee));


        assertThrows(
                BadRequestException.class,
                () -> registrationService.registerForEvent(
                        request,
                        "logged@gmail.com"
                )
        );
    }


    // =========================================================
    // 3. EVENT NOT FOUND
    // =========================================================

    @Test
    void registerForEvent_shouldThrowException_whenEventNotFound() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(request.attendeeEmail())
                .thenReturn("attendee@gmail.com");

        when(request.eventId())
                .thenReturn("event123");


        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("attendee@gmail.com");

        when(userRepository.findByEmail(
                "attendee@gmail.com"
        )).thenReturn(Optional.of(attendee));

        when(eventRepository.findById("event123"))
                .thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> registrationService.registerForEvent(
                        request,
                        "attendee@gmail.com"
                )
        );
    }


    // =========================================================
    // 4. EVENT NOT PUBLISHED
    // =========================================================

    @Test
    void registerForEvent_shouldThrowException_whenEventIsNotPublished() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(request.attendeeEmail())
                .thenReturn("attendee@gmail.com");

        when(request.eventId())
                .thenReturn("event1");

        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("attendee@gmail.com");

        when(userRepository.findByEmail(
                "attendee@gmail.com"
        )).thenReturn(Optional.of(attendee));


        Event event = createEvent();
        event.setStatus(EventStatus.DRAFT);

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        assertThrows(
                BadRequestException.class,
                () -> registrationService.registerForEvent(
                        request,
                        "attendee@gmail.com"
                )
        );
    }

    @Test
    void registerForEvent_shouldRejectEventWhenItsLocalDateHasPassed() {
        EventRegistrationRequest request = mock(EventRegistrationRequest.class);
        when(request.attendeeEmail()).thenReturn("attendee@gmail.com");
        when(request.eventId()).thenReturn("event1");

        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("attendee@gmail.com");
        when(userRepository.findByEmail("attendee@gmail.com")).thenReturn(Optional.of(attendee));

        Event event = createEvent();
        event.setStatus(EventStatus.PUBLISHED);
        event.setDate(LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")).minusDays(1));
        event.setTimeZone("Asia/Kolkata");
        when(eventRepository.findById("event1")).thenReturn(Optional.of(event));

        BadRequestException error = assertThrows(
                BadRequestException.class,
                () -> registrationService.registerForEvent(request, "attendee@gmail.com")
        );

        assertEquals("Registration is closed because the event date has passed", error.getMessage());
        verify(inventoryService, never()).reserve(any(), anyInt(), anyBoolean());
        verify(registrationRepository, never()).save(any(Registration.class));
    }


    // =========================================================
    // 5. EVENT FULL
    // =========================================================

    @Test
    void registerForEvent_shouldThrowException_whenEventIsFull() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(request.attendeeEmail())
                .thenReturn("attendee@gmail.com");

        when(request.attendeeName()).thenReturn("Attendee");

        when(request.eventId())
                .thenReturn("event1");

        when(request.ticketQuantity()).thenReturn(1);


        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("attendee@gmail.com");

        when(userRepository.findByEmail(
                "attendee@gmail.com"
        )).thenReturn(Optional.of(attendee));


        Event event = createEvent();
        event.setStatus(EventStatus.PUBLISHED);
        event.setAvailableSeats(0);

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        assertThrows(
                EventFullException.class,
                () -> registrationService.registerForEvent(
                        request,
                        "attendee@gmail.com"
                )
        );
    }


    // =========================================================
    // 6. DUPLICATE REGISTRATION
    // =========================================================

    @Test
    void registerForEvent_shouldThrowException_whenAlreadyRegistered() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(request.attendeeEmail())
                .thenReturn("attendee@gmail.com");

        when(request.attendeeName()).thenReturn("Attendee");

        when(request.eventId())
                .thenReturn("event1");

        when(request.ticketQuantity()).thenReturn(1);


        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("attendee@gmail.com");

        when(userRepository.findByEmail(
                "attendee@gmail.com"
        )).thenReturn(Optional.of(attendee));


        Event event = createEvent();
        event.setStatus(EventStatus.PUBLISHED);
        event.setAvailableSeats(10);

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        when(registrationRepository
                .existsByEventIdAndAttendeeId(
                        "event1",
                        "attendee1"
                ))
                .thenReturn(true);


        assertThrows(
                DuplicateResourceException.class,
                () -> registrationService.registerForEvent(
                        request,
                        "attendee@gmail.com"
                )
        );
    }


    // =========================================================
    // 7. SUCCESS BASIC FLOW
    // =========================================================

    @Test
    void registerForEvent_shouldRegisterSuccessfully() {

        EventRegistrationRequest request =
                mock(EventRegistrationRequest.class);

        when(request.attendeeEmail())
                .thenReturn("attendee@gmail.com");

        when(request.attendeeName())
                .thenReturn("Sanika");

        when(request.attendeePhone())
                .thenReturn("9876543210");

        when(request.eventId())
                .thenReturn("event1");

        when(request.ticketQuantity()).thenReturn(1);


        User attendee = new User();
        attendee.setId("attendee1");
        attendee.setEmail("attendee@gmail.com");
        attendee.setName("Sanika");


        when(userRepository.findByEmail(
                "attendee@gmail.com"
        )).thenReturn(Optional.of(attendee));


        Event event = createEvent();

        event.setId("event1");
        event.setStatus(EventStatus.PUBLISHED);
        event.setAvailableSeats(10);


        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));

        when(registrationRepository
                .existsByEventIdAndAttendeeId(
                        "event1",
                        "attendee1"
                ))
                .thenReturn(false);


        Registration savedRegistration =
                Registration.builder()
                        .id("registration1")
                        .eventId("event1")
                        .attendeeId("attendee1")
                        .attendeeName("Sanika")
                        .attendeeEmail("attendee@gmail.com")
                        .attendeePhone("9876543210")
                        .ticketQuantity(1)
                        .ticketHolders(java.util.List.of("Sanika"))
                        .status(RegistrationStatus.CONFIRMED)
                        .build();


        when(registrationRepository.save(
                any(Registration.class)
        )).thenReturn(savedRegistration);

        TicketType generalType = TicketType.builder()
                .id("general1")
                .priceMinor(0)
                .build();
        when(inventoryService.reserve(event, 1, false)).thenReturn(generalType);
        when(ticketService.createTicket(anyString(), anyString(), anyString(), anyString()))
                .thenReturn(com.example.eventflow_backend.model.Ticket.builder().id("ticket1").build());


        // NOTE:
        // If your actual service has ticketQuantity logic,
        // keep the mocked ticketService/ticketDeliveryService
        // behavior matching that method.


        assertDoesNotThrow(() ->
                registrationService.registerForEvent(
                        request,
                        "attendee@gmail.com"
                )
        );


        verify(registrationRepository)
                .save(any(Registration.class));

        verify(inventoryService).reserve(event, 1, false);
        verify(notificationJobService).enqueueTicketEmail(savedRegistration);
        verify(eventRepository, never()).save(any(Event.class));
    }


    private Event createEvent() {

        return Event.builder()
                .id("event1")
                .organizerId("org123")
                .name("Java Workshop")
                .description("Workshop")
                .date(LocalDate.now().plusDays(10))
                .time(LocalTime.of(10, 0))
                .location("Mumbai")
                .totalSeats(10)
                .availableSeats(10)
                .status(EventStatus.PUBLISHED)
                .build();
    }
}