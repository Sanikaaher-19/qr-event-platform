package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {
    private final AnalyticsService analyticsService;

    @GetMapping("/organizer/tickets")
    @PreAuthorize("hasRole('ORGANIZER')")
    public List<Map<String, Object>> getTickets(Authentication authentication) {
        return analyticsService.getOrganizerTickets(authentication.getName());
    }

    @GetMapping("/organizer/reports")
    @PreAuthorize("hasRole('ORGANIZER')")
    public Map<String, Object> getReports(Authentication authentication) {
        return analyticsService.getOrganizerReport(authentication.getName());
    }
}
