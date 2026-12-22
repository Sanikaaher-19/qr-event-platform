package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.CheckIn;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface CheckInRepository extends MongoRepository<CheckIn, String> {
    Optional<CheckIn> findByTicketId(String ticketId);
    boolean existsByTicketId(String ticketId);
    List<CheckIn> findByEventId(String eventId);
    long countByEventId(String eventId);
}
