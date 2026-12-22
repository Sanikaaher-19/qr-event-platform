package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;
public interface EventRepository extends MongoRepository<Event, String> {

    List<Event> findByOrganizerId(String organizerId);

    List<Event> findByStatusOrderByDateAscTimeAsc(EventStatus status);

    Optional<Event> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
