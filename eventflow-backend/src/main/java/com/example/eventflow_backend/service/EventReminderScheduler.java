package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

@Component
@RequiredArgsConstructor
public class EventReminderScheduler {
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final NotificationJobService notificationJobService;

    @Scheduled(fixedDelayString = "${eventflow.jobs.reminder-scan-ms:1800000}")
    public void enqueueNextDayReminders() {
        for (Event event : eventRepository.findByStatusOrderByDateAscTimeAsc(EventStatus.PUBLISHED)) {
            if (event.getDate() == null || event.getTime() == null) continue;
            ZoneId zone = ZoneId.of(event.getTimeZone() == null ? "Asia/Kolkata" : event.getTimeZone());
            ZonedDateTime now = ZonedDateTime.now(zone);
            LocalDateTime localStart = LocalDateTime.of(event.getDate(), event.getTime());
            ZonedDateTime eventStart = localStart.atZone(zone);
            Duration untilStart = Duration.between(now, eventStart);
            if (untilStart.isNegative() || untilStart.compareTo(Duration.ofHours(24)) > 0) continue;

            for (Registration registration : registrationRepository.findByEventIdAndStatus(event.getId(), RegistrationStatus.CONFIRMED)) {
                notificationJobService.enqueueEventReminder(registration, event, localStart);
            }
        }
    }
}