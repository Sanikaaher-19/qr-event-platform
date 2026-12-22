package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.CheckInRequest;
import com.example.eventflow_backend.exception.AlreadyCheckedInException;
import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.ForbiddenException;
import com.example.eventflow_backend.exception.InvalidQrException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;

import com.example.eventflow_backend.model.CheckIn;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.model.TicketStatus;
import com.example.eventflow_backend.model.User;

import com.example.eventflow_backend.repository.CheckInRepository;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.TicketRepository;
import com.example.eventflow_backend.repository.UserRepository;

import com.mongodb.client.result.UpdateResult;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CheckInServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CheckInRepository checkInRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MongoTemplate mongoTemplate;

    @InjectMocks
    private CheckInService checkInService;


    // =========================================================
    // 1. ORGANIZER NOT FOUND
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenOrganizerNotFound() {

        CheckInRequest request =
                new CheckInRequest("qr-token");


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }


    // =========================================================
    // 2. BLANK QR
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenQrIsBlank() {

        CheckInRequest request =
                new CheckInRequest("   ");


        User organizer = new User();

        organizer.setId("org1");
        organizer.setEmail("organizer@gmail.com");


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.of(organizer));


        assertThrows(
                InvalidQrException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }


    // =========================================================
    // 3. INVALID QR
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenQrIsInvalid() {

        CheckInRequest request =
                new CheckInRequest("invalid-qr");


        User organizer = new User();

        organizer.setId("org1");
        organizer.setEmail("organizer@gmail.com");


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.of(organizer));


        when(ticketRepository.findByQrToken(
                "invalid-qr"
        )).thenReturn(Optional.empty());


        assertThrows(
                InvalidQrException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }


    // =========================================================
    // 4. EVENT NOT FOUND
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenEventNotFound() {

        CheckInRequest request =
                new CheckInRequest("valid-qr");


        User organizer = new User();

        organizer.setId("org1");
        organizer.setEmail("organizer@gmail.com");


        Ticket ticket = Ticket.builder()
                .id("ticket1")
                .eventId("event1")
                .qrToken("valid-qr")
                .status(TicketStatus.ACTIVE)
                .build();


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.of(organizer));

        when(ticketRepository.findByQrToken(
                "valid-qr"
        )).thenReturn(Optional.of(ticket));

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }


    // =========================================================
    // 5. WRONG ORGANIZER
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenWrongOrganizer() {

        CheckInRequest request =
                new CheckInRequest("valid-qr");


        User organizer = new User();

        organizer.setId("wrongOrg");
        organizer.setEmail("wrong@gmail.com");


        Ticket ticket = Ticket.builder()
                .id("ticket1")
                .eventId("event1")
                .qrToken("valid-qr")
                .status(TicketStatus.ACTIVE)
                .build();


        Event event = Event.builder()
                .id("event1")
                .organizerId("realOrg")
                .status(EventStatus.PUBLISHED)
                .build();


        when(userRepository.findByEmail(
                "wrong@gmail.com"
        )).thenReturn(Optional.of(organizer));

        when(ticketRepository.findByQrToken(
                "valid-qr"
        )).thenReturn(Optional.of(ticket));

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        assertThrows(
                ForbiddenException.class,
                () -> checkInService.checkIn(
                        request,
                        "wrong@gmail.com"
                )
        );
    }


    // =========================================================
    // 6. EVENT NOT ACTIVE
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenEventIsNotPublished() {

        CheckInRequest request =
                new CheckInRequest("valid-qr");


        User organizer = new User();

        organizer.setId("org1");
        organizer.setEmail("organizer@gmail.com");


        Ticket ticket = Ticket.builder()
                .id("ticket1")
                .eventId("event1")
                .qrToken("valid-qr")
                .status(TicketStatus.ACTIVE)
                .build();


        Event event = Event.builder()
                .id("event1")
                .organizerId("org1")
                .status(EventStatus.DRAFT)
                .build();


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.of(organizer));

        when(ticketRepository.findByQrToken(
                "valid-qr"
        )).thenReturn(Optional.of(ticket));

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        assertThrows(
                BadRequestException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }


    // =========================================================
    // 7. ALREADY CHECKED IN
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenAlreadyCheckedIn() {

        CheckInRequest request =
                new CheckInRequest("valid-qr");


        User organizer = new User();

        organizer.setId("org1");
        organizer.setEmail("organizer@gmail.com");


        Ticket ticket = Ticket.builder()
                .id("ticket1")
                .eventId("event1")
                .qrToken("valid-qr")
                .status(TicketStatus.ACTIVE)
                .build();


        Event event = Event.builder()
                .id("event1")
                .organizerId("org1")
                .status(EventStatus.PUBLISHED)
                .build();


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.of(organizer));

        when(ticketRepository.findByQrToken(
                "valid-qr"
        )).thenReturn(Optional.of(ticket));

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));

        when(checkInRepository.existsByTicketId(
                "ticket1"
        )).thenReturn(true);


        assertThrows(
                AlreadyCheckedInException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }


    // =========================================================
    // 8. INACTIVE TICKET
    // =========================================================

    @Test
    void checkIn_shouldThrowException_whenTicketIsNotActive() {

        CheckInRequest request =
                new CheckInRequest("valid-qr");


        User organizer = new User();

        organizer.setId("org1");
        organizer.setEmail("organizer@gmail.com");


        Ticket ticket = Ticket.builder()
                .id("ticket1")
                .eventId("event1")
                .qrToken("valid-qr")
                .status(TicketStatus.USED)
                .build();


        Event event = Event.builder()
                .id("event1")
                .organizerId("org1")
                .status(EventStatus.PUBLISHED)
                .build();


        when(userRepository.findByEmail(
                "organizer@gmail.com"
        )).thenReturn(Optional.of(organizer));

        when(ticketRepository.findByQrToken(
                "valid-qr"
        )).thenReturn(Optional.of(ticket));

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));

        when(checkInRepository.existsByTicketId(
                "ticket1"
        )).thenReturn(false);


        assertThrows(
                BadRequestException.class,
                () -> checkInService.checkIn(
                        request,
                        "organizer@gmail.com"
                )
        );
    }
}