package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.model.Notification;
import com.example.eventflow_backend.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping("/mine")
    @PreAuthorize("hasRole('ATTENDEE')")
    public List<Notification> getMyNotifications(Authentication authentication) {
        return notificationService.getNotificationsForAttendee(authentication.getName());
    }
}
