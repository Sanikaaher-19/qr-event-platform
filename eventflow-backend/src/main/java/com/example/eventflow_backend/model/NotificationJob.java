package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "notificationJobs")
@CompoundIndex(name = "notification_job_dedupe_unique", def = "{'dedupeKey': 1}", unique = true)
@CompoundIndex(name = "notification_job_due", def = "{'status': 1, 'nextAttemptAt': 1}")
public class NotificationJob {
    @Id
    private String id;

    private String type;
    private String recipient;
    private String userId;
    private String eventId;
    private String registrationId;
    private String dedupeKey;
    private String status;
    private int attempts;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime sentAt;
    private String lastError;
}