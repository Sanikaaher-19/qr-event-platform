package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface RegistrationRepository extends MongoRepository<Registration, String> {
    // Find all registrations for a particular event
    List<Registration> findByEventId(String eventId);

    List<Registration> findByEventIdAndStatus(String eventId, RegistrationStatus status);

    List<Registration> findByEventIdIn(List<String> eventIds);

    List<Registration> findByAttendeeId(String attendeeId);

    long countByEventIdIn(List<String> eventIds);

    // Check whether this attendee has already registered
    // for the given event.
    boolean existsByEventIdAndAttendeeId(
            String eventId,
            String attendeeId
    );
}
