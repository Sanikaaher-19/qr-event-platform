package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.AuthResponse;
import com.example.eventflow_backend.dto.LoginRequest;
import com.example.eventflow_backend.dto.RegisterRequest;
import com.example.eventflow_backend.dto.UserResponse;
import com.example.eventflow_backend.model.User;
import com.example.eventflow_backend.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register/organizer")
    public ResponseEntity<UserResponse> registerOrganizer(@Valid @RequestBody RegisterRequest request) {
        User user = authService.registerOrganizer(request);
        UserResponse response = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                String.valueOf(user.getRole()),
                String.valueOf(user.getStatus())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/register/attendee")
    public ResponseEntity<UserResponse> registerAttendee(@Valid @RequestBody RegisterRequest request) {
        User user = authService.registerAttendee(request);
        UserResponse response = new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                String.valueOf(user.getRole()),
                String.valueOf(user.getStatus())
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/test")
    public ResponseEntity<String> testProtected() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth != null && auth.getName() != null ? auth.getName() : "unknown";
        return ResponseEntity.ok("You are authenticated: " + email);
    }

    @GetMapping("/test/organizer")
    @PreAuthorize("hasRole('ORGANIZER')")
    public ResponseEntity<String> organizerOnly() {
        return ResponseEntity.ok("Organizer access granted");
    }

    @GetMapping("/test/attendee")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<String> attendeeOnly() {
        return ResponseEntity.ok("Attendee access granted");
    }

    @GetMapping("/test/admin")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<String> adminOnly() {
        return ResponseEntity.ok("Super admin access granted");
    }
}