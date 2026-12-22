package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.NotificationJob;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class NotificationJobWorker {
    private static final int MAX_ATTEMPTS = 6;

    private final MongoTemplate mongoTemplate;
    private final TicketDeliveryService ticketDeliveryService;

    @Scheduled(fixedDelayString = "${eventflow.jobs.notification-poll-ms:5000}")
    public void sendDueTicketEmails() {
        for (int processed = 0; processed < 20; processed++) {
            NotificationJob job = claimNextJob();
            if (job == null) return;

            try {
                if ("TICKET_EMAIL".equals(job.getType())) {
                    ticketDeliveryService.sendRegistrationTicketsByEmail(job.getRegistrationId());
                } else if ("EVENT_REMINDER".equals(job.getType())) {
                    ticketDeliveryService.sendEventReminderEmail(job.getRegistrationId(), job.getEventId());
                } else {
                    throw new IllegalStateException("Unsupported notification job type");
                }
                mongoTemplate.updateFirst(
                        Query.query(Criteria.where("id").is(job.getId()).and("status").is("SENDING")),
                        new Update().set("status", "SENT").set("sentAt", LocalDateTime.now()).set("updatedAt", LocalDateTime.now()),
                        NotificationJob.class
                );
            } catch (RuntimeException failure) {
                scheduleRetry(job, failure);
            }
        }
    }

    private NotificationJob claimNextJob() {
        LocalDateTime now = LocalDateTime.now();
        Criteria duePending = new Criteria().andOperator(
                Criteria.where("status").is("PENDING"),
                Criteria.where("nextAttemptAt").lte(now)
        );
        Criteria staleSending = new Criteria().andOperator(
                Criteria.where("status").is("SENDING"),
                Criteria.where("updatedAt").lte(now.minusMinutes(10))
        );
        Query query = Query.query(new Criteria().orOperator(duePending, staleSending))
                .with(Sort.by(Sort.Direction.ASC, "nextAttemptAt"));

        // findAndModify is the worker claim: only one app instance can move a due job to SENDING.
        return mongoTemplate.findAndModify(
                query,
                new Update().set("status", "SENDING").set("updatedAt", now).inc("attempts", 1),
                FindAndModifyOptions.options().returnNew(true),
                NotificationJob.class
        );
    }

    private void scheduleRetry(NotificationJob job, RuntimeException failure) {
        int attempt = Math.max(1, job.getAttempts());
        boolean exhausted = attempt >= MAX_ATTEMPTS;
        long delayMinutes = Math.min(60, 1L << Math.min(attempt - 1, 6));
        Update update = new Update()
                .set("status", exhausted ? "FAILED" : "PENDING")
                .set("updatedAt", LocalDateTime.now())
                .set("lastError", failure.getClass().getSimpleName());
        if (!exhausted) update.set("nextAttemptAt", LocalDateTime.now().plusMinutes(delayMinutes));

        mongoTemplate.updateFirst(
                Query.query(Criteria.where("id").is(job.getId()).and("status").is("SENDING")),
                update,
                NotificationJob.class
        );
    }
}