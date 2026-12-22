package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.CheckInRequest;
import com.example.eventflow_backend.model.CheckIn;
import com.example.eventflow_backend.service.CheckInService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkins")
@RequiredArgsConstructor
public class CheckInController {
    private final CheckInService checkInService;

    @PostMapping("/scan")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<CheckIn> scanTicket(
            @Valid @RequestBody CheckInRequest request,
            Authentication authentication
    ) {
        return ResponseEntity.ok(checkInService.checkIn(request, authentication.getName()));
    }
}
