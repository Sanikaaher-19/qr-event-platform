package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.CreateEventRequest;
import com.example.eventflow_backend.dto.EventResponse;
import com.example.eventflow_backend.service.EventService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;


    // =========================================================
    // CREATE EVENT
    // =========================================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse createEvent(
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication
    ) {

        String organizerId =
                authentication.getName();

        return eventService.createEvent(
                request,
                organizerId
        );
    }


    // =========================================================
    // UPLOAD EVENT POSTER
    // =========================================================

    @PostMapping("/{eventId}/poster")
    public EventResponse uploadPoster(
            @PathVariable String eventId,
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {

        String organizerId =
                authentication.getName();

        return eventService.uploadPoster(
                eventId,
                organizerId,
                file
        );
    }


    // =========================================================
    // GET MY EVENTS
    // =========================================================

    @GetMapping("/my-events")
    public List<EventResponse> getMyEvents(
            Authentication authentication
    ) {

        String organizerId =
                authentication.getName();

        return eventService.getMyEvents(
                organizerId
        );
    }


    // =========================================================
    // DASHBOARD STATS
    // =========================================================

    @GetMapping("/my-events/stats")
    public Map<String, Object> getDashboardStats(
            Authentication authentication
    ) {

        return eventService.getDashboardStats(
                authentication.getName()
        );
    }


    // =========================================================
    // GET ORGANIZER EVENT
    // =========================================================

    @GetMapping("/{eventId}")
    public EventResponse getOrganizerEvent(
            @PathVariable String eventId,
            Authentication authentication
    ) {

        return eventService.getOrganizerEvent(
                eventId,
                authentication.getName()
        );
    }


    // =========================================================
    // GET PUBLIC EVENTS
    // =========================================================

    @GetMapping("/public")
    public List<EventResponse> getPublicEvents() {

        return eventService.getPublicEvents();
    }


    // =========================================================
    // GET PUBLIC EVENT BY SLUG
    // =========================================================

    @GetMapping("/public/{slug}")
    public EventResponse getPublicEvent(
            @PathVariable String slug
    ) {

        return eventService.getPublicEventBySlug(
                slug
        );
    }


    // =========================================================
    // PUBLISH EVENT
    // =========================================================

    @PatchMapping("/{eventId}/publish")
    public EventResponse publishEvent(
            @PathVariable String eventId,
            Authentication authentication
    ) {

        String organizerId =
                authentication.getName();

        return eventService.publishEvent(
                eventId,
                organizerId
        );
    }


    // =========================================================
    // UPDATE EVENT
    // =========================================================

    @PutMapping("/{eventId}")
    public EventResponse updateEvent(
            @PathVariable String eventId,
            @Valid @RequestBody CreateEventRequest request,
            Authentication authentication
    ) {

        return eventService.updateEvent(
                eventId,
                request,
                authentication.getName()
        );
    }


    // =========================================================
    // CANCEL EVENT
    // =========================================================

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelEvent(
            @PathVariable String eventId,
            Authentication authentication
    ) {

        eventService.cancelEvent(
                eventId,
                authentication.getName()
        );
    }
}