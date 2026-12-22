package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.CreateEventRequest;
import com.example.eventflow_backend.dto.EventResponse;
import com.example.eventflow_backend.exception.BadRequestException;
import com.example.eventflow_backend.exception.ForbiddenException;
import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.EventType;
import com.example.eventflow_backend.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;

    private final com.example.eventflow_backend.repository.RegistrationRepository registrationRepository;

    private final NotificationService notificationService;


    // =========================================================
    // CREATE EVENT
    // =========================================================

    public EventResponse createEvent(
            CreateEventRequest request,
            String organizerId
    ) {

        validateEventRequest(request);

        Event event = Event.builder()
                .organizerId(organizerId)
                .name(request.name())
                .description(request.description())
                .posterUrl(normalizePosterUrl(request.posterUrl()))
                .minimumAge(request.minimumAge())
                .termsAndConditions(
                        normalizeTerms(request.termsAndConditions())
                )
                .genre(
                        normalizeText(request.genre())
                )
                .language(
                        normalizeText(request.language())
                )
                .date(request.date())
                .time(request.time())
                .timeZone(normalizeTimeZone(request.timeZone()))
                .location(request.location())
                .totalSeats(request.totalSeats())
                .availableSeats(request.totalSeats())
                .eventType(request.eventType())
                .tickitPrice(
                        request.eventType().name().equals("FREE")
                                ? 0.0
                                : request.ticketPrice()
                )
                .status(EventStatus.DRAFT)
                .slug(generateUniqueSlug(request.name()))
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        Event savedEvent =
                eventRepository.save(event);

        return convertToResponse(savedEvent);
    }


    // =========================================================
    // GET MY EVENTS
    // =========================================================

    public List<EventResponse> getMyEvents(
            String organizerId
    ) {

        return eventRepository
                .findByOrganizerId(organizerId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }


    // =========================================================
    // DASHBOARD STATS
    // =========================================================

    public Map<String, Object> getDashboardStats(
            String organizerId
    ) {

        List<Event> events =
                eventRepository.findByOrganizerId(
                        organizerId
                );

        List<String> eventIds =
                events.stream()
                        .map(Event::getId)
                        .toList();

        long registrations =
                eventIds.isEmpty()
                        ? 0
                        : registrationRepository
                        .countByEventIdIn(eventIds);

        Map<String, Object> stats =
                new HashMap<>();

        stats.put(
                "totalEvents",
                events.size()
        );

        stats.put(
                "upcomingEvents",
                events.stream()
                        .filter(event -> !EventLifecycle.hasDatePassed(event))
                        .count()
        );

        stats.put(
                "totalAttendees",
                registrations
        );

        stats.put(
                "availableSeats",
                events.stream()
                        .map(Event::getAvailableSeats)
                        .filter(
                                java.util.Objects::nonNull
                        )
                        .mapToInt(Integer::intValue)
                        .sum()
        );

        stats.put(
                "totalRevenue",
                null
        );

        stats.put(
                "checkInsToday",
                null
        );

        return stats;
    }


    // =========================================================
    // GET PUBLIC EVENTS
    // =========================================================

    public List<EventResponse> getPublicEvents() {

        return eventRepository
                .findByStatusOrderByDateAscTimeAsc(
                        EventStatus.PUBLISHED
                )
                .stream()
                .filter(event -> !EventLifecycle.hasDatePassed(event))
                .map(this::convertToResponse)
                .toList();
    }


    // =========================================================
    // PUBLISH EVENT
    // =========================================================

    public EventResponse publishEvent(
            String eventId,
            String organizerId
    ) {

        Event event =
                findOrganizerEvent(
                        eventId,
                        organizerId
                );

        event.setStatus(
                EventStatus.PUBLISHED
        );

        event.setUpdatedAt(
                LocalDateTime.now()
        );

        Event savedEvent =
                eventRepository.save(event);

        return convertToResponse(savedEvent);
    }


    // =========================================================
    // GET ORGANIZER EVENT
    // =========================================================

    public EventResponse getOrganizerEvent(
            String eventId,
            String organizerId
    ) {

        return convertToResponse(
                findOrganizerEvent(
                        eventId,
                        organizerId
                )
        );
    }


    // =========================================================
    // UPDATE EVENT
    // =========================================================

    public EventResponse updateEvent(
            String eventId,
            CreateEventRequest request,
            String organizerId
    ) {

        validateEventRequest(request);

        Event event =
                findOrganizerEvent(
                        eventId,
                        organizerId
                );

        int previousTotalSeats =
                event.getTotalSeats() == null
                        ? 0
                        : event.getTotalSeats();

        int previousAvailableSeats =
                event.getAvailableSeats() == null
                        ? 0
                        : event.getAvailableSeats();

        int requestedTotalSeats =
                request.totalSeats();

        int bookedSeats =
                Math.max(
                        0,
                        previousTotalSeats
                                - previousAvailableSeats
                );

        if (requestedTotalSeats < bookedSeats) {

            throw new BadRequestException(
                    "Total seats cannot be less than already booked tickets"
            );
        }

        event.setName(
                request.name()
        );

        event.setDescription(
                request.description()
        );

        event.setPosterUrl(
                normalizePosterUrl(
                        request.posterUrl()
                )
        );

        event.setMinimumAge(
                request.minimumAge()
        );

        event.setTermsAndConditions(
                normalizeTerms(
                        request.termsAndConditions()
                )
        );

        event.setGenre(
                normalizeText(
                        request.genre()
                )
        );

        event.setLanguage(
                normalizeText(
                        request.language()
                )
        );

        event.setDate(
                request.date()
        );

        event.setTime(
                request.time()
        );

        event.setTimeZone(normalizeTimeZone(request.timeZone()));

        event.setLocation(
                request.location()
        );

        event.setTotalSeats(
                requestedTotalSeats
        );

        event.setAvailableSeats(
                requestedTotalSeats
                        - bookedSeats
        );

        event.setEventType(
                request.eventType()
        );

        event.setTickitPrice(
                request.eventType()
                        .name()
                        .equals("FREE")
                        ? 0.0
                        : request.ticketPrice()
        );

        event.setUpdatedAt(
                LocalDateTime.now()
        );

        Event savedEvent =
                eventRepository.save(event);

        notificationService.notifyEventAttendees(
                event.getId(),
                "Event details updated",
                event.getName()
                        + " has updated event details. "
                        + "Please review the latest date, time, venue, and terms."
        );

        return convertToResponse(savedEvent);
    }


    // =========================================================
    // CANCEL EVENT
    // =========================================================

    public void cancelEvent(
            String eventId,
            String organizerId
    ) {

        Event event =
                findOrganizerEvent(
                        eventId,
                        organizerId
                );

        event.setStatus(
                EventStatus.CANCELLED
        );

        event.setUpdatedAt(
                LocalDateTime.now()
        );

        eventRepository.save(event);

        notificationService.notifyEventAttendees(
                event.getId(),
                "Event cancelled",
                event.getName()
                        + " has been cancelled by the organizer."
        );
    }


    // =========================================================
    // ⭐ UPLOAD EVENT POSTER
    // =========================================================

    public EventResponse uploadPoster(
            String eventId,
            String organizerId,
            MultipartFile file
    ) {

        // -----------------------------------------------------
        // Check whether event belongs to logged-in organizer
        // -----------------------------------------------------

        Event event =
                findOrganizerEvent(
                        eventId,
                        organizerId
                );


        // -----------------------------------------------------
        // Validate file exists
        // -----------------------------------------------------

        if (file == null || file.isEmpty()) {

            throw new BadRequestException(
                    "Please select an event poster image"
            );
        }


        // -----------------------------------------------------
        // Validate image type
        // -----------------------------------------------------

        String contentType =
                file.getContentType();

        if (
                contentType == null
                        || !contentType.startsWith("image/")
        ) {

            throw new BadRequestException(
                    "Only image files are allowed"
            );
        }


        // -----------------------------------------------------
        // Maximum 2 MB
        // -----------------------------------------------------

        long maxFileSize =
                2 * 1024 * 1024;

        if (file.getSize() > maxFileSize) {

            throw new BadRequestException(
                    "Poster image must be 2 MB or smaller"
            );
        }


        // -----------------------------------------------------
        // Decide extension
        // -----------------------------------------------------

        String extension;

        if (
                "image/png".equalsIgnoreCase(
                        contentType
                )
        ) {

            extension = ".png";

        } else if (
                "image/jpeg".equalsIgnoreCase(
                        contentType
                )
                        || "image/jpg".equalsIgnoreCase(
                        contentType
                )
        ) {

            extension = ".jpg";

        } else if (
                "image/webp".equalsIgnoreCase(
                        contentType
                )
        ) {

            extension = ".webp";

        } else {

            throw new BadRequestException(
                    "Only PNG, JPG, JPEG and WEBP images are allowed"
            );
        }


        // -----------------------------------------------------
        // Create uploads/events directory
        // -----------------------------------------------------

        Path uploadDirectory =
                Paths.get(
                        "uploads",
                        "events"
                );

        try {

            Files.createDirectories(
                    uploadDirectory
            );

        } catch (IOException exception) {

            throw new BadRequestException(
                    "Could not create poster upload directory"
            );
        }


        // -----------------------------------------------------
        // Generate unique filename
        // -----------------------------------------------------

        String fileName =
                UUID.randomUUID()
                        + extension;

        Path filePath =
                uploadDirectory.resolve(
                        fileName
                );


        // -----------------------------------------------------
        // Save file
        // -----------------------------------------------------

        try {

            Files.copy(
                    file.getInputStream(),
                    filePath,
                    StandardCopyOption.REPLACE_EXISTING
            );

        } catch (IOException exception) {

            throw new BadRequestException(
                    "Could not save event poster"
            );
        }


        // -----------------------------------------------------
        // Store ONLY URL in MongoDB
        // -----------------------------------------------------

        String posterUrl =
                "/uploads/events/"
                        + fileName;

        event.setPosterUrl(
                posterUrl
        );

        event.setUpdatedAt(
                LocalDateTime.now()
        );

        Event savedEvent =
                eventRepository.save(event);

        return convertToResponse(
                savedEvent
        );
    }


    // =========================================================
    // FIND ORGANIZER EVENT
    // =========================================================

    private Event findOrganizerEvent(
            String eventId,
            String organizerId
    ) {

        Event event =
                eventRepository.findById(eventId)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Event not found"
                                        )
                        );

        if (
                event.getOrganizerId() == null
                        || !event.getOrganizerId()
                        .equalsIgnoreCase(
                                organizerId
                        )
        ) {

            throw new ForbiddenException(
                    "You are not allowed to manage this event"
            );
        }

        return event;
    }


    // =========================================================
    // CONVERT EVENT → RESPONSE
    // =========================================================

    private EventResponse convertToResponse(
            Event event
    ) {

        return new EventResponse(

                event.getId(),

                event.getName(),

                event.getDescription(),

                event.getPosterUrl(),

                event.getMinimumAge(),

                event.getTermsAndConditions(),

                event.getGenre(),

                event.getLanguage(),

                event.getDate(),

                event.getTime(),

                event.getTimeZone() == null ? "Asia/Kolkata" : event.getTimeZone(),

                event.getLocation(),

                event.getTotalSeats(),

                event.getAvailableSeats(),

                event.getEventType(),

                event.getTickitPrice(),

                EventLifecycle.effectiveStatus(event),

                event.getSlug(),

                event.getCreatedAt(),

                event.getUpdatedAt()
        );
    }


    // =========================================================
    // NORMALIZE POSTER URL
    // =========================================================

    private String normalizePosterUrl(
            String posterUrl
    ) {

        if (
                posterUrl == null
                        || posterUrl.isBlank()
        ) {

            return null;
        }

        return posterUrl.trim();
    }

        private String normalizeTimeZone(String timeZone) {
                if (timeZone == null || timeZone.isBlank()) return "Asia/Kolkata";
                try {
                        return ZoneId.of(timeZone.trim()).getId();
                } catch (DateTimeException invalidZone) {
                        throw new BadRequestException("A valid IANA event timezone is required");
                }
        }


    // =========================================================
    // NORMALIZE TERMS
    // =========================================================

    private String normalizeTerms(
            String termsAndConditions
    ) {

        if (
                termsAndConditions == null
                        || termsAndConditions.isBlank()
        ) {

            return null;
        }

        return termsAndConditions.trim();
    }


    // =========================================================
    // NORMALIZE TEXT
    // =========================================================

    private String normalizeText(
            String value
    ) {

        if (
                value == null
                        || value.isBlank()
        ) {

            return null;
        }

        return value.trim();
    }


    // =========================================================
    // ⭐ GENERATE UNIQUE EVENT SLUG
    // =========================================================

    private String generateUniqueSlug(
            String name
    ) {

        String baseSlug =
                name
                        .toLowerCase(Locale.ROOT)
                        .trim()
                        .replaceAll(
                                "[^a-z0-9\\s-]",
                                ""
                        )
                        .replaceAll(
                                "\\s+",
                                "-"
                        )
                        .replaceAll(
                                "-+",
                                "-"
                        );

        // If name contains only non-English characters
        // and therefore becomes empty
        if (baseSlug.isBlank()) {

            baseSlug =
                    "event-"
                            + UUID.randomUUID()
                            .toString()
                            .substring(
                                    0,
                                    8
                            );
        }

        String slug =
                baseSlug;

        int counter = 2;

        // =====================================================
        // ⭐ IMPORTANT FIX
        // =====================================================

        while (
                eventRepository.existsBySlug(slug)
        ) {

            slug =
                    baseSlug
                            + "-"
                            + counter;

            // ⭐ THIS WAS MISSING BEFORE
            counter++;
        }

        return slug;
    }


    // =========================================================
    // GET PUBLIC EVENT BY SLUG
    // =========================================================

    public EventResponse getPublicEventBySlug(
            String slug
    ) {

        Event event =
                eventRepository.findBySlug(slug)
                        .orElseThrow(
                                () ->
                                        new ResourceNotFoundException(
                                                "Event not found"
                                        )
                        );

        EventStatus effectiveStatus = EventLifecycle.effectiveStatus(event);
        if (effectiveStatus != EventStatus.PUBLISHED
                && effectiveStatus != EventStatus.COMPLETED) {

            throw new BadRequestException(
                    "Event is not published"
            );
        }

        return convertToResponse(
                event
        );
    }


    // =========================================================
    // VALIDATE EVENT REQUEST
    // =========================================================

    private void validateEventRequest(
            CreateEventRequest request
    ) {

        if (
                request.eventType()
                        == EventType.PAID
                        &&
                        (
                                request.ticketPrice() == null
                                        ||
                                        request.ticketPrice() <= 0
                        )
        ) {

            throw new BadRequestException(
                    "Ticket price is required for paid events"
            );
        }


        if (
                request.eventType()
                        == EventType.FREE
                        &&
                        request.ticketPrice() != null
                        &&
                        request.ticketPrice() > 0
        ) {

            throw new BadRequestException(
                    "Free events cannot have a ticket price"
            );
        }


        if (
                request.date() != null
                        &&
                        request.time() != null
        ) {

            ZoneId eventZone = ZoneId.of(normalizeTimeZone(request.timeZone()));
            LocalDateTime eventDateTime =
                    LocalDateTime.of(request.date(), request.time());

            if (
                    eventDateTime.isBefore(
                            LocalDateTime.now(eventZone)
                    )
            ) {

                throw new BadRequestException(
                        "Event date and time cannot be in the past"
                );
            }
        }
    }
}