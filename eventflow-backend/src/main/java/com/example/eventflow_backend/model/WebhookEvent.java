package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "webhookEvents")
public class WebhookEvent {
    @Id
    private String id;

    @Indexed(unique = true)
    private String providerEventId;

    private String eventType;
    private String status;
    private LocalDateTime receivedAt;
    private LocalDateTime processedAt;
}