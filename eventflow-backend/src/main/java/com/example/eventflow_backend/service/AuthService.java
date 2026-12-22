package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.AuthResponse;
import com.example.eventflow_backend.dto.LoginRequest;
import com.example.eventflow_backend.dto.RegisterRequest;
import com.example.eventflow_backend.exception.DuplicateResourceException;
import com.example.eventflow_backend.exception.UnauthorizedException;
import com.example.eventflow_backend.model.Role;
import com.example.eventflow_backend.model.User;
import com.example.eventflow_backend.model.UserStatus;
import com.example.eventflow_backend.repository.UserRepository;
import com.example.eventflow_backend.security.JwtService;

import jakarta.validation.Valid;

import org.jspecify.annotations.Nullable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public User registerOrganizer(RegisterRequest request) {
        return register(request, Role.ORGANIZER);
    }

    public User registerAttendee(RegisterRequest request) {
        return register(request, Role.ATTENDEE);
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        if (user.getStatus() == UserStatus.BLOCKED || user.getStatus() == UserStatus.INACTIVE) {
            throw new UnauthorizedException("Account is not active");
        }

        String token = jwtService.generateToken(user.getEmail(), user.getRole());
        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole().name());
    }

    private User register(RegisterRequest request, Role role) {
        String email = normalizeEmail(request.getEmail());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already registered");
        }

        User user = new User();
        user.setName(request.getName().trim());
        user.setEmail(email);
        user.setPhone(request.getPhone().trim());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());

        return userRepository.save(user);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
