package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.NotificationJob;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.Registration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class NotificationJobService {
    private final MongoTemplate mongoTemplate;

    public void enqueueTicketEmail(Registration registration) {
        LocalDateTime now = LocalDateTime.now();
        String dedupeKey = "ticket-email:" + registration.getId();

        // Upsert with a unique dedupe key makes retries safe: the same registration creates one delivery job.
        mongoTemplate.findAndModify(
                Query.query(Criteria.where("dedupeKey").is(dedupeKey)),
                new Update()
                        .setOnInsert("type", "TICKET_EMAIL")
                        .setOnInsert("recipient", registration.getAttendeeEmail())
                        .setOnInsert("userId", registration.getAttendeeId())
                        .setOnInsert("eventId", registration.getEventId())
                        .setOnInsert("registrationId", registration.getId())
                        .setOnInsert("dedupeKey", dedupeKey)
                        .setOnInsert("status", "PENDING")
                        .setOnInsert("attempts", 0)
                        .setOnInsert("nextAttemptAt", now)
                        .setOnInsert("createdAt", now)
                        .setOnInsert("updatedAt", now),
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                NotificationJob.class
        );
    }

    public void enqueueEventReminder(Registration registration, Event event, LocalDateTime startsAt) {
        LocalDateTime now = LocalDateTime.now();
        String dedupeKey = "event-reminder:" + event.getId() + ":" + registration.getId() + ":" + startsAt;
        mongoTemplate.findAndModify(
                Query.query(Criteria.where("dedupeKey").is(dedupeKey)),
                new Update()
                        .setOnInsert("type", "EVENT_REMINDER")
                        .setOnInsert("recipient", registration.getAttendeeEmail())
                        .setOnInsert("userId", registration.getAttendeeId())
                        .setOnInsert("eventId", event.getId())
                        .setOnInsert("registrationId", registration.getId())
                        .setOnInsert("dedupeKey", dedupeKey)
                        .setOnInsert("status", "PENDING")
                        .setOnInsert("attempts", 0)
                        .setOnInsert("nextAttemptAt", now)
                        .setOnInsert("createdAt", now)
                        .setOnInsert("updatedAt", now),
                FindAndModifyOptions.options().upsert(true).returnNew(true),
                NotificationJob.class
        );
    }
}