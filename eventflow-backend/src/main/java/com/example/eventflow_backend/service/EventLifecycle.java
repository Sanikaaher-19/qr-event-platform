package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;

import java.time.LocalDate;
import java.time.ZoneId;

public final class EventLifecycle {

    private static final ZoneId DEFAULT_TIME_ZONE = ZoneId.of("Asia/Kolkata");

    private EventLifecycle() {
    }

    public static LocalDate todayInEventTimeZone(Event event) {
        String timeZone = event.getTimeZone();
        ZoneId zoneId = timeZone == null || timeZone.isBlank()
                ? DEFAULT_TIME_ZONE
                : ZoneId.of(timeZone);
        return LocalDate.now(zoneId);
    }

    public static boolean hasDatePassed(Event event) {
        return event.getDate() == null
                || event.getDate().isBefore(todayInEventTimeZone(event));
    }

    public static boolean isRegistrationOpen(Event event) {
        return event.getStatus() == EventStatus.PUBLISHED && !hasDatePassed(event);
    }

    public static EventStatus effectiveStatus(Event event) {
        if (event.getStatus() == EventStatus.PUBLISHED && hasDatePassed(event)) {
            return EventStatus.COMPLETED;
        }
        return event.getStatus();
    }
}
