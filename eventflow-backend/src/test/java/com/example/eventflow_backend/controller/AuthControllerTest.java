package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.AuthResponse;
import com.example.eventflow_backend.dto.LoginRequest;
import com.example.eventflow_backend.dto.RegisterRequest;
import com.example.eventflow_backend.model.Role;
import com.example.eventflow_backend.model.User;
import com.example.eventflow_backend.model.UserStatus;
import com.example.eventflow_backend.security.CustomUserDetailsService;
import com.example.eventflow_backend.security.JwtService;
import com.example.eventflow_backend.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(AuthController.class)
@Import({
        com.example.eventflow_backend.security.SecurityConfig.class,
        com.example.eventflow_backend.exception.ApiResponseAdvice.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;


    // =========================================================
    // ORGANIZER REGISTRATION
    // =========================================================

    @Test
    void registerOrganizer_shouldReturn201() throws Exception {

        RegisterRequest request = new RegisterRequest();

        request.setName("Sanika");
        request.setEmail("sanika@gmail.com");
        request.setPhone("9876543210");
        request.setPassword("Password@123");


        User user = new User();

        user.setId("user123");
        user.setName("Sanika");
        user.setEmail("sanika@gmail.com");
        user.setPhone("9876543210");
        user.setRole(Role.ORGANIZER);
        user.setStatus(UserStatus.ACTIVE);


        when(authService.registerOrganizer(
                any(RegisterRequest.class)
        )).thenReturn(user);


        mockMvc.perform(
                        post("/api/auth/register/organizer")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value("user123"))
                .andExpect(jsonPath("$.data.name").value("Sanika"))
                .andExpect(jsonPath("$.data.email").value("sanika@gmail.com"))
                .andExpect(jsonPath("$.data.role").value("ORGANIZER"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }


    // =========================================================
    // ATTENDEE REGISTRATION
    // =========================================================

    @Test
    void registerAttendee_shouldReturn201() throws Exception {

        RegisterRequest request = new RegisterRequest();

        request.setName("Test Attendee");
        request.setEmail("attendee@gmail.com");
        request.setPhone("9876543210");
        request.setPassword("Password@123");


        User user = new User();

        user.setId("attendee123");
        user.setName("Test Attendee");
        user.setEmail("attendee@gmail.com");
        user.setPhone("9876543210");
        user.setRole(Role.ATTENDEE);
        user.setStatus(UserStatus.ACTIVE);


        when(authService.registerAttendee(
                any(RegisterRequest.class)
        )).thenReturn(user);


        mockMvc.perform(
                        post("/api/auth/register/attendee")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value("attendee123"))
                .andExpect(jsonPath("$.data.role").value("ATTENDEE"));
    }


    // =========================================================
    // LOGIN
    // =========================================================

    @Test
    void login_shouldReturn200() throws Exception {

        LoginRequest request = new LoginRequest();

        request.setEmail("sanika@gmail.com");
        request.setPassword("Password@123");


        AuthResponse response = new AuthResponse(
                "jwt-token",
                "user123",
                "Sanika",
                "sanika@gmail.com",
                "ORGANIZER"
        );


        when(authService.login(
                any(LoginRequest.class)
        )).thenReturn(response);


        mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(request)
                                )
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.email").value("sanika@gmail.com"));
    }


    // =========================================================
    // PROTECTED ENDPOINT
    // =========================================================

    @Test
    @WithMockUser(username = "organizer@gmail.com")
    void testProtected_shouldReturn200() throws Exception {

        mockMvc.perform(
                        get("/api/auth/test")
                )
                .andExpect(status().isOk())
                .andExpect(content().string("You are authenticated: organizer@gmail.com"));
    }


    // =========================================================
    // ORGANIZER ACCESS
    // =========================================================

    @Test
    @WithMockUser(
            username = "organizer@gmail.com",
            roles = "ORGANIZER"
    )
    void organizerOnly_shouldReturn200() throws Exception {

        mockMvc.perform(
                        get("/api/auth/test/organizer")
                )
                .andExpect(status().isOk())
                .andExpect(content().string("Organizer access granted"));
    }


    // =========================================================
    // ATTENDEE CANNOT ACCESS ORGANIZER
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void organizerOnly_withAttendee_shouldReturn403()
            throws Exception {

        mockMvc.perform(
                        get("/api/auth/test/organizer")
                )
                .andExpect(status().isForbidden());
    }


    // =========================================================
    // ATTENDEE ACCESS
    // =========================================================

    @Test
    @WithMockUser(
            username = "attendee@gmail.com",
            roles = "ATTENDEE"
    )
    void attendeeOnly_shouldReturn200() throws Exception {

        mockMvc.perform(
                        get("/api/auth/test/attendee")
                )
                .andExpect(status().isOk())
                .andExpect(content().string("Attendee access granted"));
    }


    // =========================================================
    // ADMIN ACCESS
    // =========================================================

    @Test
    @WithMockUser(
            username = "admin@gmail.com",
            roles = "SUPER_ADMIN"
    )
    void adminOnly_shouldReturn200() throws Exception {

        mockMvc.perform(
                        get("/api/auth/test/admin")
                )
                .andExpect(status().isOk())
                .andExpect(content().string("Super admin access granted"));
    }
}