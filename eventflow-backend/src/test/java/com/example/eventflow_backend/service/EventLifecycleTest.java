package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventLifecycleTest {

    @Test
    void effectiveStatusCompletesPublishedEventAfterItsLocalDate() {
        Event event = Event.builder()
                .date(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1))
                .timeZone("Asia/Kolkata")
                .status(EventStatus.PUBLISHED)
                .build();

        assertEquals(EventStatus.COMPLETED, EventLifecycle.effectiveStatus(event));
    }

    @Test
    void effectiveStatusKeepsEventOpenThroughoutItsLocalDate() {
        Event event = Event.builder()
                .date(LocalDate.now(ZoneId.of("Asia/Kolkata")))
                .timeZone("Asia/Kolkata")
                .status(EventStatus.PUBLISHED)
                .build();

        assertEquals(EventStatus.PUBLISHED, EventLifecycle.effectiveStatus(event));
    }
}
