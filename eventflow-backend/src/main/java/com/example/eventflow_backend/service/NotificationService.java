package com.example.eventflow_backend.service;

import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.Notification;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.User;
import com.example.eventflow_backend.repository.NotificationRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;

    public void notifyEventAttendees(String eventId, String title, String message) {
        List<Registration> registrations = registrationRepository.findByEventId(eventId);
        List<Notification> notifications = registrations.stream()
                .map(registration -> Notification.builder()
                        .attendeeId(registration.getAttendeeId())
                        .eventId(eventId)
                        .title(title)
                        .message(message)
                        .read(false)
                        .createdAt(LocalDateTime.now())
                        .build())
                .toList();

        if (!notifications.isEmpty()) {
            notificationRepository.saveAll(notifications);
        }
    }

    public List<Notification> getNotificationsForAttendee(String attendeeEmail) {
        User attendee = userRepository.findByEmail(attendeeEmail)
                .orElseThrow(() -> new ResourceNotFoundException("Attendee not found"));
        return notificationRepository.findByAttendeeIdOrderByCreatedAtDesc(attendee.getId());
    }
}
