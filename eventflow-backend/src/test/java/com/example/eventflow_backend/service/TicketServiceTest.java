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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private TicketService ticketService;


    // =========================================================
    // 1. CREATE TICKET - SUCCESS
    // =========================================================

    @Test
    void createTicket_shouldCreateTicketSuccessfully() {

        String registrationId = "registration123";
        String attendeeEmail = "attendee@gmail.com";


        // -----------------------------------------------------
        // Attendee
        // -----------------------------------------------------

        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setName("Test Attendee");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        // -----------------------------------------------------
        // Registration
        // -----------------------------------------------------

        Registration registration = new Registration();

        registration.setId(registrationId);
        registration.setEventId("event123");
        registration.setAttendeeId("attendee123");
        registration.setAttendeeName("Test Attendee");
        registration.setAttendeeEmail(attendeeEmail);
        registration.setAttendeePhone("9876543210");
        registration.setStatus(RegistrationStatus.CONFIRMED);


        when(registrationRepository.findById(
                registrationId
        )).thenReturn(Optional.of(registration));


        // -----------------------------------------------------
        // Unique ticket number / QR token
        // -----------------------------------------------------

        when(ticketRepository.existsByTicketNumber(
                any(String.class)
        )).thenReturn(false);

        when(ticketRepository.existsByQrToken(
                any(String.class)
        )).thenReturn(false);


        // -----------------------------------------------------
        // Save
        // -----------------------------------------------------

        when(ticketRepository.save(
                any(Ticket.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));


        // -----------------------------------------------------
        // CALL SERVICE
        // -----------------------------------------------------

        Ticket result = ticketService.createTicket(
                registrationId,
                attendeeEmail
        );


        // -----------------------------------------------------
        // ASSERTIONS
        // -----------------------------------------------------

        assertNotNull(result);

        assertEquals(
                registrationId,
                result.getRegistrationId()
        );

        assertEquals(
                "event123",
                result.getEventId()
        );

        assertEquals(
                "attendee123",
                result.getAttendeeId()
        );

        assertEquals(
                "Test Attendee",
                result.getHolderName()
        );

        assertEquals(
                attendeeEmail,
                result.getHolderEmail()
        );

        assertEquals(
                "9876543210",
                result.getHolderPhone()
        );

        assertNotNull(result.getTicketNumber());

        assertTrue(
                result.getTicketNumber().startsWith("EVT-")
        );

        assertNotNull(result.getQrToken());

        assertEquals(
                TicketStatus.ACTIVE,
                result.getStatus()
        );

        assertNotNull(result.getIssuedAt());

        assertNotNull(result.getUpdatedAt());


        // -----------------------------------------------------
        // VERIFY REPOSITORY CALL
        // -----------------------------------------------------

        verify(userRepository)
                .findByEmail(attendeeEmail);

        verify(registrationRepository)
                .findById(registrationId);

        verify(ticketRepository)
                .save(any(Ticket.class));
    }


    // =========================================================
    // 2. DUPLICATE TICKET
    // =========================================================

    @Test
    void createTicket_shouldThrowException_whenRegistrationIsNotConfirmed() {

        String registrationId = "registration123";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        Registration registration = new Registration();

        registration.setId(registrationId);
        registration.setEventId("event123");
        registration.setAttendeeId("attendee123");
        registration.setAttendeeEmail(attendeeEmail);
        registration.setStatus(RegistrationStatus.PENDING);


        when(registrationRepository.findById(
                registrationId
        )).thenReturn(Optional.of(registration));


        assertThrows(
                ForbiddenException.class,
                () -> ticketService.createTicket(
                        registrationId,
                        attendeeEmail
                )
        );


        verify(userRepository)
                .findByEmail(attendeeEmail);

        verify(registrationRepository)
                .findById(registrationId);

        verify(ticketRepository, never())
                .save(any(Ticket.class));
    }


    // =========================================================
    // 3. ATTENDEE NOT FOUND
    // =========================================================

    @Test
    void createTicket_shouldThrowException_whenAttendeeNotFound() {

        String registrationId = "registration123";
        String attendeeEmail = "missing@gmail.com";


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.createTicket(
                        registrationId,
                        attendeeEmail
                )
        );


        verify(userRepository)
                .findByEmail(attendeeEmail);


        verify(registrationRepository, never())
                .findById(any(String.class));


        verify(ticketRepository, never())
                .save(any(Ticket.class));
    }


    // =========================================================
    // 4. REGISTRATION NOT FOUND
    // =========================================================

    @Test
    void createTicket_shouldThrowException_whenRegistrationNotFound() {

        String registrationId = "registration123";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        when(registrationRepository.findById(
                registrationId
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.createTicket(
                        registrationId,
                        attendeeEmail
                )
        );


        verify(registrationRepository)
                .findById(registrationId);


        verify(ticketRepository, never())
                .save(any(Ticket.class));
    }


    // =========================================================
    // 5. WRONG ATTENDEE
    // =========================================================

    @Test
    void createTicket_shouldThrowException_whenAttendeeDoesNotOwnRegistration() {

        String registrationId = "registration123";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        Registration registration = new Registration();

        registration.setId(registrationId);
        registration.setEventId("event123");

        // Different attendee ID
        registration.setAttendeeId("another-attendee");


        when(registrationRepository.findById(
                registrationId
        )).thenReturn(Optional.of(registration));


        assertThrows(
                ForbiddenException.class,
                () -> ticketService.createTicket(
                        registrationId,
                        attendeeEmail
                )
        );


        verify(ticketRepository, never())
                .save(any(Ticket.class));
    }


    // =========================================================
    // 6. CREATE TICKET WITH CUSTOM HOLDER DETAILS
    // =========================================================

    @Test
    void createTicket_shouldUseCustomHolderDetails_whenProvided() {

        String registrationId = "registration123";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        Registration registration = new Registration();

        registration.setId(registrationId);
        registration.setEventId("event123");
        registration.setAttendeeId("attendee123");
        registration.setAttendeeName("Original Name");
        registration.setAttendeeEmail(attendeeEmail);
        registration.setAttendeePhone("1111111111");
        registration.setStatus(RegistrationStatus.CONFIRMED);


        when(registrationRepository.findById(
                registrationId
        )).thenReturn(Optional.of(registration));


        when(ticketRepository.existsByTicketNumber(
                any(String.class)
        )).thenReturn(false);

        when(ticketRepository.existsByQrToken(
                any(String.class)
        )).thenReturn(false);


        when(ticketRepository.save(
                any(Ticket.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));


        Ticket result = ticketService.createTicket(
                registrationId,
                attendeeEmail,
                "Custom Holder",
                "9999999999"
        );


        assertNotNull(result);

        assertEquals(
                "Custom Holder",
                result.getHolderName()
        );

        assertEquals(
                "9999999999",
                result.getHolderPhone()
        );

        assertEquals(
                attendeeEmail,
                result.getHolderEmail()
        );
    }


    // =========================================================
    // 7. GET TICKET BY ID - SUCCESS
    // =========================================================

    @Test
    void getTicketById_shouldReturnTicket_whenTicketExists() {

        String ticketId = "ticket123";


        Ticket ticket = new Ticket();

        ticket.setId(ticketId);
        ticket.setTicketNumber("EVT-ABC12345");
        ticket.setQrToken("qr-token");


        when(ticketRepository.findById(
                ticketId
        )).thenReturn(Optional.of(ticket));


        Ticket result =
                ticketService.getTicketById(ticketId);


        assertNotNull(result);

        assertEquals(
                ticketId,
                result.getId()
        );

        assertEquals(
                "EVT-ABC12345",
                result.getTicketNumber()
        );

        assertEquals(
                "qr-token",
                result.getQrToken()
        );


        verify(ticketRepository)
                .findById(ticketId);
    }


    // =========================================================
    // 8. GET TICKET BY ID - NOT FOUND
    // =========================================================

    @Test
    void getTicketById_shouldThrowException_whenTicketDoesNotExist() {

        String ticketId = "missing-ticket";


        when(ticketRepository.findById(
                ticketId
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.getTicketById(ticketId)
        );


        verify(ticketRepository)
                .findById(ticketId);
    }


    // =========================================================
    // 9. FIND TICKET BY REGISTRATION ID
    // =========================================================

    @Test
    void findByRegistrationId_shouldReturnTicket() {

        String registrationId = "registration123";


        Ticket ticket = new Ticket();

        ticket.setId("ticket123");
        ticket.setRegistrationId(registrationId);


        when(ticketRepository.findByRegistrationId(
                registrationId
        )).thenReturn(Optional.of(ticket));


        Optional<Ticket> result =
                ticketService.findByRegistrationId(
                        registrationId
                );


        assertTrue(result.isPresent());

        assertEquals(
                "ticket123",
                result.get().getId()
        );

        assertEquals(
                registrationId,
                result.get().getRegistrationId()
        );


        verify(ticketRepository)
                .findByRegistrationId(registrationId);
    }


    // =========================================================
    // 10. FIND TICKET BY REGISTRATION ID - EMPTY
    // =========================================================

    @Test
    void findByRegistrationId_shouldReturnEmpty_whenTicketDoesNotExist() {

        String registrationId = "registration123";


        when(ticketRepository.findByRegistrationId(
                registrationId
        )).thenReturn(Optional.empty());


        Optional<Ticket> result =
                ticketService.findByRegistrationId(
                        registrationId
                );


        assertFalse(result.isPresent());


        verify(ticketRepository)
                .findByRegistrationId(registrationId);
    }


    // =========================================================
    // 11. FIND ALL TICKETS BY REGISTRATION ID
    // =========================================================

    @Test
    void findAllByRegistrationId_shouldReturnTickets() {

        String registrationId = "registration123";


        Ticket ticket1 = new Ticket();

        ticket1.setId("ticket1");
        ticket1.setRegistrationId(registrationId);


        Ticket ticket2 = new Ticket();

        ticket2.setId("ticket2");
        ticket2.setRegistrationId(registrationId);


        when(ticketRepository.findAllByRegistrationId(
                registrationId
        )).thenReturn(
                List.of(ticket1, ticket2)
        );


        List<Ticket> result =
                ticketService.findAllByRegistrationId(
                        registrationId
                );


        assertNotNull(result);

        assertEquals(
                2,
                result.size()
        );

        assertEquals(
                "ticket1",
                result.get(0).getId()
        );

        assertEquals(
                "ticket2",
                result.get(1).getId()
        );


        verify(ticketRepository)
                .findAllByRegistrationId(registrationId);
    }


    // =========================================================
    // 12. GET TICKET FOR ATTENDEE - SUCCESS
    // =========================================================

    @Test
    void getTicketForAttendee_shouldReturnTicket_whenOwnerMatches() {

        String ticketId = "ticket123";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        Ticket ticket = new Ticket();

        ticket.setId(ticketId);
        ticket.setAttendeeId("attendee123");
        ticket.setTicketNumber("EVT-ABC12345");


        when(ticketRepository.findById(
                ticketId
        )).thenReturn(Optional.of(ticket));


        Ticket result =
                ticketService.getTicketForAttendee(
                        ticketId,
                        attendeeEmail
                );


        assertNotNull(result);

        assertEquals(
                ticketId,
                result.getId()
        );

        assertEquals(
                "attendee123",
                result.getAttendeeId()
        );


        verify(userRepository)
                .findByEmail(attendeeEmail);

        verify(ticketRepository)
                .findById(ticketId);
    }


    // =========================================================
    // 13. GET TICKET FOR ATTENDEE - ATTENDEE NOT FOUND
    // =========================================================

    @Test
    void getTicketForAttendee_shouldThrowException_whenAttendeeNotFound() {

        String ticketId = "ticket123";
        String attendeeEmail = "missing@gmail.com";


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.getTicketForAttendee(
                        ticketId,
                        attendeeEmail
                )
        );


        verify(ticketRepository, never())
                .findById(any(String.class));
    }


    // =========================================================
    // 14. GET TICKET FOR ATTENDEE - TICKET NOT FOUND
    // =========================================================

    @Test
    void getTicketForAttendee_shouldThrowException_whenTicketNotFound() {

        String ticketId = "missing-ticket";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        when(ticketRepository.findById(
                ticketId
        )).thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> ticketService.getTicketForAttendee(
                        ticketId,
                        attendeeEmail
                )
        );


        verify(ticketRepository)
                .findById(ticketId);
    }


    // =========================================================
    // 15. GET TICKET FOR ATTENDEE - WRONG OWNER
    // =========================================================

    @Test
    void getTicketForAttendee_shouldThrowException_whenTicketBelongsToAnotherAttendee() {

        String ticketId = "ticket123";
        String attendeeEmail = "attendee@gmail.com";


        User attendee = new User();

        attendee.setId("attendee123");
        attendee.setEmail(attendeeEmail);


        when(userRepository.findByEmail(
                attendeeEmail
        )).thenReturn(Optional.of(attendee));


        Ticket ticket = new Ticket();

        ticket.setId(ticketId);

        // Ticket belongs to another attendee
        ticket.setAttendeeId("another-attendee");


        when(ticketRepository.findById(
                ticketId
        )).thenReturn(Optional.of(ticket));


        assertThrows(
                ForbiddenException.class,
                () -> ticketService.getTicketForAttendee(
                        ticketId,
                        attendeeEmail
                )
        );


        verify(ticketRepository)
                .findById(ticketId);
    }
}