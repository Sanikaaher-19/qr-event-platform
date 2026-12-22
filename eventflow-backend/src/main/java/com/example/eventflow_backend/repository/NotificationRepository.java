package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    List<Notification> findByAttendeeIdOrderByCreatedAtDesc(String attendeeId);
}
