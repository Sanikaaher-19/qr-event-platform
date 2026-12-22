package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.WebhookEvent;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface WebhookEventRepository extends MongoRepository<WebhookEvent, String> {
    boolean existsByProviderEventId(String providerEventId);
}