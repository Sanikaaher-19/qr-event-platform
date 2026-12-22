package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.TicketType;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface TicketTypeRepository extends MongoRepository<TicketType, String> {
    Optional<TicketType> findFirstByEventIdAndActiveTrueOrderByCreatedAtAsc(String eventId);
}