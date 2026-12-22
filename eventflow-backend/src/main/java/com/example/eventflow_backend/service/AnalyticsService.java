package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.model.TicketStatus;
import com.example.eventflow_backend.repository.CheckInRepository;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketRepository ticketRepository;
    private final CheckInRepository checkInRepository;

    public List<Map<String, Object>> getOrganizerTickets(String organizerId) {
        List<Event> events = eventRepository.findByOrganizerId(organizerId);
        Map<String, Event> eventsById = events.stream()
                .collect(Collectors.toMap(Event::getId, event -> event));
        List<String> eventIds = events.stream().map(Event::getId).toList();

        if (eventIds.isEmpty()) {
            return List.of();
        }

        return ticketRepository.findByEventIdIn(eventIds)
                .stream()
                .sorted(Comparator.comparing(Ticket::getIssuedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(ticket -> {
                    Event event = eventsById.get(ticket.getEventId());
                    Map<String, Object> row = new java.util.HashMap<>();
                    row.put("id", ticket.getId());
                    row.put("registrationId", ticket.getRegistrationId());
                    row.put("ticketNumber", ticket.getTicketNumber());
                    row.put("eventId", ticket.getEventId());
                    row.put("eventName", event == null ? "Event" : event.getName());
                    row.put("attendeeName", ticket.getHolderName() == null ? "Attendee" : ticket.getHolderName());
                    row.put("status", ticket.getStatus());
                    row.put("issuedAt", ticket.getIssuedAt());
                    row.put("checkedIn", ticket.getStatus() == TicketStatus.USED);
                    row.put("price", event == null || event.getTickitPrice() == null ? 0 : event.getTickitPrice());
                    return row;
                })
                .toList();
    }

    public Map<String, Object> getOrganizerReport(String organizerId) {
        List<Event> events = eventRepository.findByOrganizerId(organizerId);
        List<String> eventIds = events.stream().map(Event::getId).toList();
        List<Ticket> tickets = eventIds.isEmpty() ? List.of() : ticketRepository.findByEventIdIn(eventIds);

        long totalRegistrations = eventIds.isEmpty() ? 0 : registrationRepository.countByEventIdIn(eventIds);
        long totalTickets = tickets.size();
        long checkedIn = tickets.stream().filter(ticket -> ticket.getStatus() == TicketStatus.USED).count();
        long activeTickets = tickets.stream().filter(ticket -> ticket.getStatus() == TicketStatus.ACTIVE).count();
        long cancelledTickets = tickets.stream().filter(ticket -> ticket.getStatus() == TicketStatus.CANCELLED).count();
        double estimatedRevenue = events.stream()
                .mapToDouble(event -> {
                    long eventTickets = tickets.stream().filter(ticket -> event.getId().equals(ticket.getEventId())).count();
                    return eventTickets * (event.getTickitPrice() == null ? 0 : event.getTickitPrice());
                })
                .sum();

        List<Map<String, Object>> eventReports = events.stream()
                .map(event -> {
                    long eventRegistrations = registrationRepository.findByEventId(event.getId()).size();
                    long eventTickets = tickets.stream().filter(ticket -> event.getId().equals(ticket.getEventId())).count();
                    long eventCheckedIn = checkInRepository.countByEventId(event.getId());
                    int capacity = event.getTotalSeats() == null ? 0 : event.getTotalSeats();
                        Map<String, Object> row = new java.util.HashMap<>();
                        row.put("eventId", event.getId());
                        row.put("eventName", event.getName());
                        row.put("posterUrl", event.getPosterUrl() == null ? "" : event.getPosterUrl());
                        row.put("status", event.getStatus());
                        row.put("date", event.getDate());
                        row.put("registrations", eventRegistrations);
                        row.put("tickets", eventTickets);
                        row.put("checkedIn", eventCheckedIn);
                        row.put("remainingSeats", event.getAvailableSeats() == null ? 0 : event.getAvailableSeats());
                        row.put("capacity", capacity);
                        row.put("occupancyPercent", capacity == 0 ? 0 : Math.round((eventRegistrations * 100.0) / capacity));
                        return row;
                })
                .toList();

        return Map.of(
                "totalEvents", events.size(),
                "totalRegistrations", totalRegistrations,
                "totalTickets", totalTickets,
                "activeTickets", activeTickets,
                "checkedIn", checkedIn,
                "cancelledTickets", cancelledTickets,
                "estimatedRevenue", estimatedRevenue,
                "events", eventReports
        );
    }
}
