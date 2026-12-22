package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.CreateEventRequest;
import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.ForbiddenException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.EventType;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private EventService eventService;


    // =========================================================
    // 1. GET MY EVENTS
    // =========================================================

    @Test
    void getMyEvents_shouldReturnOrganizerEvents() {

        Event event = createEvent();

        when(eventRepository.findByOrganizerId("org123"))
                .thenReturn(List.of(event));

        var result = eventService.getMyEvents("org123");

        assertNotNull(result);
        assertEquals(1, result.size());

        verify(eventRepository)
                .findByOrganizerId("org123");
    }


    // =========================================================
    // 2. GET DASHBOARD STATS
    // =========================================================

    @Test
    void getDashboardStats_shouldReturnCorrectStats() {

        Event event = createEvent();

        event.setId("event1");
        event.setAvailableSeats(70);
        event.setTotalSeats(100);
        event.setDate(LocalDate.now().plusDays(5));

        when(eventRepository.findByOrganizerId("org123"))
                .thenReturn(List.of(event));

        when(registrationRepository.countByEventIdIn(List.of("event1")))
                .thenReturn(30L);


        var result =
                eventService.getDashboardStats("org123");


        assertEquals(1, result.get("totalEvents"));
        assertEquals(1L, result.get("upcomingEvents"));
        assertEquals(30L, result.get("totalAttendees"));
        assertEquals(70, result.get("availableSeats"));
    }


    // =========================================================
    // 3. PUBLISH EVENT
    // =========================================================

    @Test
    void publishEvent_shouldPublishEvent() {

        Event event = createEvent();

        event.setId("event1");
        event.setOrganizerId("org123");
        event.setStatus(EventStatus.DRAFT);

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));

        when(eventRepository.save(event))
                .thenReturn(event);


        var result =
                eventService.publishEvent(
                        "event1",
                        "org123"
                );


        assertEquals(EventStatus.PUBLISHED, event.getStatus());

        verify(eventRepository).save(event);
    }


    // =========================================================
    // 4. PUBLISH EVENT - NOT FOUND
    // =========================================================

    @Test
    void publishEvent_shouldThrowException_whenEventNotFound() {

        when(eventRepository.findById("wrong"))
                .thenReturn(Optional.empty());


        assertThrows(
                ResourceNotFoundException.class,
                () -> eventService.publishEvent(
                        "wrong",
                        "org123"
                )
        );
    }


    // =========================================================
    // 5. PUBLISH EVENT - WRONG ORGANIZER
    // =========================================================

    @Test
    void publishEvent_shouldThrowException_whenWrongOrganizer() {

        Event event = createEvent();

        event.setId("event1");
        event.setOrganizerId("owner123");

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        assertThrows(
                ForbiddenException.class,
                () -> eventService.publishEvent(
                        "event1",
                        "wrongOrganizer"
                )
        );

        verify(eventRepository, never()).save(any());
    }


    // =========================================================
    // 6. GET PUBLIC EVENT
    // =========================================================

    @Test
    void getPublicEventBySlug_shouldReturnPublishedEvent() {

        Event event = createEvent();

        event.setSlug("java-workshop");
        event.setStatus(EventStatus.PUBLISHED);

        when(eventRepository.findBySlug("java-workshop"))
                .thenReturn(Optional.of(event));


        var result =
                eventService.getPublicEventBySlug(
                        "java-workshop"
                );


        assertNotNull(result);
    }


    // =========================================================
    // 7. PUBLIC EVENT NOT PUBLISHED
    // =========================================================

    @Test
    void getPublicEventBySlug_shouldThrowException_whenNotPublished() {

        Event event = createEvent();

        event.setSlug("draft-event");
        event.setStatus(EventStatus.DRAFT);

        when(eventRepository.findBySlug("draft-event"))
                .thenReturn(Optional.of(event));


        assertThrows(
                BadRequestException.class,
                () -> eventService.getPublicEventBySlug(
                        "draft-event"
                )
        );
    }


    // =========================================================
    // 8. CANCEL EVENT
    // =========================================================

    @Test
    void cancelEvent_shouldCancelEventAndNotifyUsers() {

        Event event = createEvent();

        event.setId("event1");
        event.setOrganizerId("org123");
        event.setStatus(EventStatus.PUBLISHED);
        event.setName("Java Workshop");

        when(eventRepository.findById("event1"))
                .thenReturn(Optional.of(event));


        eventService.cancelEvent(
                "event1",
                "org123"
        );


        assertEquals(
                EventStatus.CANCELLED,
                event.getStatus()
        );

        verify(eventRepository).save(event);

        verify(notificationService).notifyEventAttendees(
                eq("event1"),
                eq("Event cancelled"),
                contains("Java Workshop")
        );
    }


    // =========================================================
    // HELPER
    // =========================================================

    private Event createEvent() {

        return Event.builder()
                .id("event1")
                .organizerId("org123")
                .name("Java Workshop")
                .description("Spring Boot Workshop")
                .date(LocalDate.now().plusDays(10))
                .time(LocalTime.of(10, 0))
                .location("Mumbai")
                .totalSeats(100)
                .availableSeats(100)
                .eventType(EventType.FREE)
                .tickitPrice(0.0)
                .status(EventStatus.DRAFT)
                .slug("java-workshop")
                .build();
    }
}