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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;


@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;


    // =========================================================
    // 1. ORGANIZER REGISTRATION
    // =========================================================

    @Test
    void registerOrganizer_shouldCreateOrganizerSuccessfully() {

        RegisterRequest request = new RegisterRequest();

        request.setName("Test User");
        request.setEmail("test@gmail.com");
        request.setPhone("9876543210");
        request.setPassword("Password@123");


        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("encoded-password");


        User savedUser = new User();

        savedUser.setId("user123");
        savedUser.setName("Test User");
        savedUser.setEmail("test@gmail.com");
        savedUser.setPhone("9876543210");
        savedUser.setPassword("encoded-password");
        savedUser.setRole(Role.ORGANIZER);
        savedUser.setStatus(UserStatus.ACTIVE);


        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);


        User result =
                authService.registerOrganizer(request);


        assertNotNull(result);

        assertEquals("user123", result.getId());
        assertEquals("Test User", result.getName());
        assertEquals("test@gmail.com", result.getEmail());
        assertEquals("9876543210", result.getPhone());
        assertEquals(Role.ORGANIZER, result.getRole());
        assertEquals(UserStatus.ACTIVE, result.getStatus());


        verify(userRepository)
                .existsByEmail("test@gmail.com");

        verify(passwordEncoder)
                .encode("Password@123");

        verify(userRepository)
                .save(any(User.class));
    }


    // =========================================================
    // 2. ATTENDEE REGISTRATION
    // =========================================================

    @Test
    void registerAttendee_shouldCreateAttendeeSuccessfully() {

        RegisterRequest request = new RegisterRequest();

        request.setName("Test Attendee");
        request.setEmail("attendee@gmail.com");
        request.setPhone("9876543210");
        request.setPassword("Password@123");


        when(userRepository.existsByEmail("attendee@gmail.com"))
                .thenReturn(false);

        when(passwordEncoder.encode("Password@123"))
                .thenReturn("encoded-password");


        User savedUser = new User();

        savedUser.setId("attendee123");
        savedUser.setName("Test Attendee");
        savedUser.setEmail("attendee@gmail.com");
        savedUser.setPhone("9876543210");
        savedUser.setPassword("encoded-password");
        savedUser.setRole(Role.ATTENDEE);
        savedUser.setStatus(UserStatus.ACTIVE);


        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);


        User result =
                authService.registerAttendee(request);


        assertNotNull(result);

        assertEquals("attendee123", result.getId());
        assertEquals("Test Attendee", result.getName());
        assertEquals("attendee@gmail.com", result.getEmail());
        assertEquals(Role.ATTENDEE, result.getRole());
        assertEquals(UserStatus.ACTIVE, result.getStatus());


        verify(userRepository)
                .existsByEmail("attendee@gmail.com");

        verify(passwordEncoder)
                .encode("Password@123");

        verify(userRepository)
                .save(any(User.class));
    }


    // =========================================================
    // 3. DUPLICATE EMAIL
    // =========================================================

    @Test
    void registerOrganizer_shouldThrowException_whenEmailAlreadyExists() {

        RegisterRequest request = new RegisterRequest();

        request.setName("Test User");
        request.setEmail("test@gmail.com");
        request.setPhone("9876543210");
        request.setPassword("Password@123");


        when(userRepository.existsByEmail("test@gmail.com"))
                .thenReturn(true);


        assertThrows(
                DuplicateResourceException.class,
                () -> authService.registerOrganizer(request)
        );


        verify(userRepository)
                .existsByEmail("test@gmail.com");

        verify(userRepository, never())
                .save(any(User.class));

        verify(passwordEncoder, never())
                .encode(any());
    }


    // =========================================================
    // 4. SUCCESSFUL LOGIN
    // =========================================================

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsAreValid() {

        LoginRequest request = new LoginRequest();

        request.setEmail("test@gmail.com");
        request.setPassword("Password@123");


        User user = new User();

        user.setId("user123");
        user.setName("Test User");
        user.setEmail("test@gmail.com");
        user.setPassword("encoded-password");
        user.setRole(Role.ORGANIZER);
        user.setStatus(UserStatus.ACTIVE);


        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(
                "Password@123",
                "encoded-password"
        )).thenReturn(true);


        when(jwtService.generateToken(
                "test@gmail.com",
                Role.ORGANIZER
        )).thenReturn("jwt-token");


        AuthResponse response =
                authService.login(request);


        assertNotNull(response);

        // IMPORTANT:
        // AuthResponse uses getters, not token(), userId(), etc.

        assertEquals("jwt-token", response.getToken());
        assertEquals("user123", response.getUserId());
        assertEquals("Test User", response.getName());
        assertEquals("test@gmail.com", response.getEmail());
        assertEquals("ORGANIZER", response.getRole());


        verify(jwtService).generateToken(
                "test@gmail.com",
                Role.ORGANIZER
        );
    }


    // =========================================================
    // 5. UNKNOWN EMAIL
    // =========================================================

    @Test
    void login_shouldThrowException_whenEmailDoesNotExist() {

        LoginRequest request = new LoginRequest();

        request.setEmail("unknown@gmail.com");
        request.setPassword("Password@123");


        when(userRepository.findByEmail("unknown@gmail.com"))
                .thenReturn(Optional.empty());


        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request)
        );


        verify(passwordEncoder, never())
                .matches(any(), any());

        verify(jwtService, never())
                .generateToken(
                        any(),
                        any()
                );
    }


    // =========================================================
    // 6. WRONG PASSWORD
    // =========================================================

    @Test
    void login_shouldThrowException_whenPasswordIsWrong() {

        LoginRequest request = new LoginRequest();

        request.setEmail("test@gmail.com");
        request.setPassword("WrongPassword");


        User user = new User();

        user.setId("user123");
        user.setName("Test User");
        user.setEmail("test@gmail.com");
        user.setPassword("encoded-password");
        user.setRole(Role.ORGANIZER);
        user.setStatus(UserStatus.ACTIVE);


        when(userRepository.findByEmail("test@gmail.com"))
                .thenReturn(Optional.of(user));


        when(passwordEncoder.matches(
                "WrongPassword",
                "encoded-password"
        )).thenReturn(false);


        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request)
        );


        verify(jwtService, never())
                .generateToken(
                        any(),
                        any()
                );
    }


    // =========================================================
    // 7. BLOCKED USER
    // =========================================================

    @Test
    void login_shouldThrowException_whenUserIsBlocked() {

        LoginRequest request = new LoginRequest();

        request.setEmail("blocked@gmail.com");
        request.setPassword("Password@123");


        User user = new User();

        user.setId("blocked123");
        user.setName("Blocked User");
        user.setEmail("blocked@gmail.com");
        user.setPassword("encoded-password");
        user.setRole(Role.ORGANIZER);
        user.setStatus(UserStatus.BLOCKED);


        when(userRepository.findByEmail("blocked@gmail.com"))
                .thenReturn(Optional.of(user));


        when(passwordEncoder.matches(
                "Password@123",
                "encoded-password"
        )).thenReturn(true);


        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request)
        );


        verify(jwtService, never())
                .generateToken(
                        any(),
                        any()
                );
    }


    // =========================================================
    // 8. INACTIVE USER
    // =========================================================

    @Test
    void login_shouldThrowException_whenUserIsInactive() {

        LoginRequest request = new LoginRequest();

        request.setEmail("inactive@gmail.com");
        request.setPassword("Password@123");


        User user = new User();

        user.setId("inactive123");
        user.setName("Inactive User");
        user.setEmail("inactive@gmail.com");
        user.setPassword("encoded-password");
        user.setRole(Role.ORGANIZER);
        user.setStatus(UserStatus.INACTIVE);


        when(userRepository.findByEmail("inactive@gmail.com"))
                .thenReturn(Optional.of(user));


        when(passwordEncoder.matches(
                "Password@123",
                "encoded-password"
        )).thenReturn(true);


        assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request)
        );


        verify(jwtService, never())
                .generateToken(
                        any(),
                        any()
                );
    }
}