package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.Ticket;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TicketRepository extends MongoRepository<Ticket, String> {
    Optional<Ticket> findByRegistrationId(String registrationId);

    List<Ticket> findAllByRegistrationId(String registrationId);

    Optional<Ticket> findByTicketNumber(String ticketNumber);

    Optional<Ticket> findByQrToken(String qrToken);

    List<Ticket> findByEventIdIn(List<String> eventIds);

    boolean existsByTicketNumber(String ticketNumber);

    boolean existsByQrToken(String qrToken);
}
