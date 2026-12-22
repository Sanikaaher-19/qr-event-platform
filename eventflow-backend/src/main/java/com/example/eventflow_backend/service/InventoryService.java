package com.example.eventflow_backend.service;

import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.EventFullException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.model.TicketType;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.TicketTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {
    private final MongoTemplate mongoTemplate;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final TicketTypeRepository ticketTypeRepository;

    @Transactional
    public TicketType reserve(Event event, int quantity, boolean paid) {
        TicketType ticketType = ensureGeneralTicketType(event);
        String eventCounter = paid ? "heldCount" : "confirmedCount";
        String typeCounter = paid ? "heldCount" : "confirmedCount";

        // The filter and decrement are one MongoDB operation, so concurrent checkouts cannot both take the same final seats.
        Event updatedEvent = mongoTemplate.findAndModify(
                Query.query(Criteria.where("id").is(event.getId())
                        .and("status").is(EventStatus.PUBLISHED)
                        .and("date").gte(EventLifecycle.todayInEventTimeZone(event))
                        .and("availableSeats").gte(quantity)),
                new Update().inc("availableSeats", -quantity).inc(eventCounter, quantity),
                FindAndModifyOptions.options().returnNew(true),
                Event.class
        );
        if (updatedEvent == null) {
            if (EventLifecycle.hasDatePassed(event)) {
                throw new BadRequestException("Registration is closed because the event date has passed");
            }
            throw new EventFullException("No seats available for this event");
        }

        TicketType updatedType = mongoTemplate.findAndModify(
                Query.query(Criteria.where("id").is(ticketType.getId())
                        .and("active").is(true)
                        .and("availableCount").gte(quantity)),
                new Update().inc("availableCount", -quantity).inc(typeCounter, quantity),
                FindAndModifyOptions.options().returnNew(true),
                TicketType.class
        );
        if (updatedType == null) {
            throw new EventFullException("No seats available for this ticket type");
        }
        return updatedType;
    }

    @Transactional
    public void confirmHold(Registration registration) {
        int quantity = registration.getTicketQuantity() == null ? 1 : registration.getTicketQuantity();
        updateHeldCounters(registration, quantity, false);
    }

    @Transactional
    public void releaseHold(Registration registration) {
        int quantity = registration.getTicketQuantity() == null ? 1 : registration.getTicketQuantity();
        updateHeldCounters(registration, quantity, true);
    }

    @Transactional
    public TicketType ensureGeneralTicketType(Event event) {
        TicketType ticketType = ticketTypeRepository.findFirstByEventIdAndActiveTrueOrderByCreatedAtAsc(event.getId())
                .orElseGet(() -> createLegacyCompatibleGeneralType(event));
        linkLegacyRegistrations(event, ticketType);
        return ticketType;
    }

    private TicketType createLegacyCompatibleGeneralType(Event event) {
        int capacity = Math.max(0, event.getTotalSeats() == null ? 0 : event.getTotalSeats());
        int available = Math.max(0, Math.min(capacity, event.getAvailableSeats() == null ? 0 : event.getAvailableSeats()));
        int previouslyReserved = capacity - available;

        // Legacy pending registrations already consumed availableSeats; classify them as holds before seeding counters.
        List<Registration> oldPending = registrationRepository.findByEventIdAndStatus(event.getId(), RegistrationStatus.PENDING);
        int legacyHeld = oldPending.stream()
                .filter(registration -> registration.getTicketTypeId() == null)
                .mapToInt(registration -> registration.getTicketQuantity() == null ? 1 : registration.getTicketQuantity())
                .sum();
        legacyHeld = Math.min(previouslyReserved, legacyHeld);
        int confirmed = previouslyReserved - legacyHeld;
        LocalDateTime now = LocalDateTime.now();

        // Seed counters only if they have never been initialized; this leaves old event documents usable during rollout.
        mongoTemplate.updateFirst(
                Query.query(Criteria.where("id").is(event.getId()).and("heldCount").is(null).and("confirmedCount").is(null)),
                new Update().set("heldCount", legacyHeld).set("confirmedCount", confirmed),
                Event.class
        );

        long priceMinor = event.getTickitPrice() == null
                ? 0
                : BigDecimal.valueOf(event.getTickitPrice()).multiply(BigDecimal.valueOf(100)).setScale(0, RoundingMode.HALF_UP).longValueExact();
        TicketType ticketType = TicketType.builder()
                .eventId(event.getId())
                .name("GENERAL")
                .priceMinor(priceMinor)
                .capacity(capacity)
                .availableCount(available)
                .heldCount(legacyHeld)
                .confirmedCount(confirmed)
                .active(true)
                .createdAt(now)
                .updatedAt(now)
                .build();
        return ticketTypeRepository.save(ticketType);
    }

    private void linkLegacyRegistrations(Event event, TicketType ticketType) {
        for (Registration registration : registrationRepository.findByEventId(event.getId())) {
            if (registration.getTicketTypeId() != null) continue;

            registration.setTicketTypeId(ticketType.getId());
            registration.setUnitPriceMinor(ticketType.getPriceMinor());
            if (registration.getStatus() == RegistrationStatus.PENDING && registration.getHoldExpiresAt() == null) {
                LocalDateTime createdAt = registration.getRegisteredAt() == null ? LocalDateTime.now() : registration.getRegisteredAt();
                registration.setHoldExpiresAt(createdAt.plusMinutes(15));
            }
            registrationRepository.save(registration);
        }
    }

    private void updateHeldCounters(Registration registration, int quantity, boolean release) {
        String eventCounter = release ? "availableSeats" : "confirmedCount";
        Update eventUpdate = new Update().inc("heldCount", -quantity).inc(eventCounter, quantity);
        Event event = mongoTemplate.findAndModify(
                Query.query(Criteria.where("id").is(registration.getEventId()).and("heldCount").gte(quantity)),
                eventUpdate,
                FindAndModifyOptions.options().returnNew(true),
                Event.class
        );
        if (event == null) {
            throw new IllegalStateException("Event hold counters are inconsistent");
        }

        String typeCounter = release ? "availableCount" : "confirmedCount";
        TicketType ticketType = mongoTemplate.findAndModify(
                Query.query(Criteria.where("id").is(registration.getTicketTypeId()).and("heldCount").gte(quantity)),
                new Update().inc("heldCount", -quantity).inc(typeCounter, quantity),
                FindAndModifyOptions.options().returnNew(true),
                TicketType.class
        );
        if (ticketType == null) {
            throw new IllegalStateException("Ticket type hold counters are inconsistent");
        }
    }
}