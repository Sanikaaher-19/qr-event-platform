package com.example.eventflow_backend.service;

import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.Ticket;

import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.TicketRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TicketDeliveryService {


    private final TicketRepository ticketRepository;

    private final RegistrationRepository registrationRepository;

    private final EventRepository eventRepository;

    private final TicketPdfService ticketPdfService;

    private final EmailService emailService;


    // =========================================================
    // SEND TICKET BY EMAIL
    // =========================================================

    public boolean sendTicketByEmail(
            String ticketId
    ) {

        // -----------------------------------------------------
        // STEP 1
        // Find ticket
        // -----------------------------------------------------

        Ticket ticket =
                ticketRepository.findById(
                                ticketId
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Ticket not found"
                                )
                        );


        // -----------------------------------------------------
        // STEP 2
        // Find registration
        // -----------------------------------------------------

        Registration registration =
                registrationRepository.findById(
                                ticket.getRegistrationId()
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Registration not found"
                                )
                        );


        // -----------------------------------------------------
        // STEP 3
        // Find event
        // -----------------------------------------------------

        Event event =
                eventRepository.findById(
                                ticket.getEventId()
                        )
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Event not found"
                                )
                        );


        // -----------------------------------------------------
        // STEP 4
        // Generate PDF
        // -----------------------------------------------------

        byte[] ticketPdf =
                ticketPdfService.generateTicketPdf(
                        ticketId
                );


        // -----------------------------------------------------
        // STEP 5
        // Send email
        // -----------------------------------------------------

        emailService.sendTicketEmail(

                registration.getAttendeeEmail(),

                registration.getAttendeeName(),

                event.getName(),

                ticket.getTicketNumber(),

                ticketPdf
        );
        return true;
    }

    public boolean sendRegistrationTicketsByEmail(String registrationId) {
        Registration registration =
                registrationRepository.findById(registrationId)
                        .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));

        java.util.List<Ticket> tickets = ticketRepository.findAllByRegistrationId(registrationId);
        if (tickets.isEmpty()) {
            throw new ResourceNotFoundException("Tickets not found");
        }

        Event event =
                eventRepository.findById(registration.getEventId())
                        .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        byte[] ticketPdf = ticketPdfService.generateTicketsPdf(
                tickets.stream().map(Ticket::getId).toList()
        );

        String ticketLabel = tickets.size() == 1
                ? tickets.get(0).getTicketNumber()
                : tickets.size() + " tickets";

        emailService.sendTicketEmail(
                registration.getAttendeeEmail(),
                registration.getAttendeeName(),
                event.getName(),
                ticketLabel,
                ticketPdf
        );

        return true;
    }

        public void sendEventReminderEmail(String registrationId, String eventId) {
                Registration registration = registrationRepository.findById(registrationId)
                                .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
                Event event = eventRepository.findById(eventId)
                                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
                if (!eventId.equals(registration.getEventId())) {
                        throw new IllegalArgumentException("Reminder event does not match registration");
                }
                emailService.sendEventReminderEmail(
                                registration.getAttendeeEmail(),
                                registration.getAttendeeName(),
                                event.getName(),
                                event.getDate(),
                                event.getTime(),
                                event.getLocation()
                );
        }
}
