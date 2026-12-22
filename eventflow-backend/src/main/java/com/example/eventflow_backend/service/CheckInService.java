package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.CheckInRequest;
import com.example.eventflow_backend.exception.AlreadyCheckedInException;
import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.ForbiddenException;
import com.example.eventflow_backend.exception.InvalidQrException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.CheckIn;
import com.example.eventflow_backend.model.CheckInStatus;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.model.TicketStatus;
import com.example.eventflow_backend.repository.CheckInRepository;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.TicketRepository;
import com.example.eventflow_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CheckInService {
    private final TicketRepository ticketRepository;
    private final CheckInRepository checkInRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final MongoTemplate mongoTemplate;

    public CheckIn checkIn(CheckInRequest request, String organizerEmail) {
        var organizer = userRepository.findByEmail(organizerEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Organizer not found"));

        String qrToken = request.qrToken() == null ? "" : request.qrToken().trim();
        if (qrToken.isBlank()) {
            throw new InvalidQrException("Invalid QR code");
        }

        Ticket ticket = ticketRepository.findByQrToken(qrToken)
                .orElseThrow(() -> new InvalidQrException("Invalid QR code"));
        Event event = eventRepository.findById(ticket.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        if (!event.getOrganizerId().equalsIgnoreCase(organizerEmail)
                && !event.getOrganizerId().equals(organizer.getId())) {
            throw new ForbiddenException("You are not allowed to check in tickets for this event");
        }
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new BadRequestException("This event is not active");
        }
        if (checkInRepository.existsByTicketId(ticket.getId())) {
            throw new AlreadyCheckedInException("This QR was already checked in");
        }
        if (ticket.getStatus() != TicketStatus.ACTIVE) {
            throw new BadRequestException("Ticket is no longer valid");
        }

        Query activeTicket = new Query(new Criteria().andOperator(
                Criteria.where("_id").is(ticket.getId()),
                Criteria.where("status").is(TicketStatus.ACTIVE)
        ));
        Update markUsed = new Update()
                .set("status", TicketStatus.USED)
                .set("updatedAt", LocalDateTime.now());
        if (mongoTemplate.updateFirst(activeTicket, markUsed, Ticket.class).getModifiedCount() != 1) {
            if (checkInRepository.existsByTicketId(ticket.getId())) {
                throw new AlreadyCheckedInException("This QR was already checked in");
            }
            throw new BadRequestException("Ticket is no longer valid");
        }

        CheckIn checkIn = CheckIn.builder()
                .ticketId(ticket.getId())
                .ticketNumber(ticket.getTicketNumber())
                .eventId(ticket.getEventId())
                .attendeeId(ticket.getAttendeeId())
                .attendeeName(ticket.getHolderName() == null ? findAttendeeName(ticket.getAttendeeId()) : ticket.getHolderName())
                .attendeeEmail(ticket.getHolderEmail() == null ? findAttendeeEmail(ticket.getAttendeeId()) : ticket.getHolderEmail())
                .checkedInAt(LocalDateTime.now())
                .checkedInBy(organizer.getId())
                .status(CheckInStatus.SUCCESS)
                .build();
        return checkInRepository.save(checkIn);
    }

    private String findAttendeeName(String attendeeId) {
        return userRepository.findById(attendeeId).map(user -> user.getName()).orElse("Attendee");
    }

    private String findAttendeeEmail(String attendeeId) {
        return userRepository.findById(attendeeId).map(user -> user.getEmail()).orElse("");
    }

}
