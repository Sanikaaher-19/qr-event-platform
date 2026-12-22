package com.example.eventflow_backend.security;

import com.example.eventflow_backend.exception.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;

import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;

import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /*
     * Custom service used by Spring Security
     * to load users from MongoDB.
     */
    private final CustomUserDetailsService customUserDetailsService;

    /*
     * Our JWT filter.
     *
     * It checks the Authorization header:
     *
     * Authorization: Bearer <JWT>
     */
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    /*
     * ObjectMapper used for custom security error responses.
     */
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(
                    SerializationFeature.WRITE_DATES_AS_TIMESTAMPS
            );

    /*
     * Constructor injection.
     */
    public SecurityConfig(
            CustomUserDetailsService customUserDetailsService,
            JwtAuthenticationFilter jwtAuthenticationFilter) {

        this.customUserDetailsService = customUserDetailsService;
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    /*
     * ---------------------------------------------------------
     * PASSWORD ENCODER
     * ---------------------------------------------------------
     *
     * Passwords are stored in MongoDB as BCrypt hashes.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    /*
     * ---------------------------------------------------------
     * AUTHENTICATION PROVIDER
     * ---------------------------------------------------------
     *
     * DaoAuthenticationProvider connects:
     *
     * Spring Security
     *       ↓
     * CustomUserDetailsService
     *       ↓
     * MongoDB
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {

        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(
                        customUserDetailsService
                );

        provider.setPasswordEncoder(passwordEncoder());

        return provider;
    }

    /*
     * ---------------------------------------------------------
     * AUTHENTICATION MANAGER
     * ---------------------------------------------------------
     *
     * Used during login authentication.
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {

        return config.getAuthenticationManager();
    }

    /*
     * ---------------------------------------------------------
     * SECURITY FILTER CHAIN
     * ---------------------------------------------------------
     */
    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http

                /*
                 * -------------------------------------------------
                 * CORS
                 * -------------------------------------------------
                 */
                .cors(cors -> {})

                /*
                 * Disable CSRF because this is a REST API
                 * using JWT authentication.
                 */
                .csrf(AbstractHttpConfigurer::disable)

                /*
                 * -------------------------------------------------
                 * SESSION MANAGEMENT
                 * -------------------------------------------------
                 *
                 * JWT authentication is stateless.
                 *
                 * Server does not maintain HTTP sessions.
                 */
                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                /*
                 * -------------------------------------------------
                 * EXCEPTION HANDLING
                 * -------------------------------------------------
                 *
                 * Security exceptions happen before
                 * controller advice, so return the same
                 * JSON shape from the filter chain.
                 */
                .exceptionHandling(exceptions -> exceptions

                        /*
                         * 401 UNAUTHORIZED
                         */
                        .authenticationEntryPoint(
                                (request, response, authException) -> {

                                    response.setStatus(
                                            HttpStatus.UNAUTHORIZED.value()
                                    );

                                    response.setContentType(
                                            MediaType.APPLICATION_JSON_VALUE
                                    );

                                    objectMapper.writeValue(
                                            response.getWriter(),
                                            new ErrorResponse(
                                                    HttpStatus.UNAUTHORIZED.value(),
                                                    "UNAUTHORIZED",
                                                    "Authentication is required",
                                                    request.getRequestURI(),
                                                    requestId(request)
                                            )
                                    );
                                }
                        )

                        /*
                         * 403 FORBIDDEN
                         */
                        .accessDeniedHandler(
                                (request, response, accessDeniedException) -> {

                                    response.setStatus(
                                            HttpStatus.FORBIDDEN.value()
                                    );

                                    response.setContentType(
                                            MediaType.APPLICATION_JSON_VALUE
                                    );

                                    objectMapper.writeValue(
                                            response.getWriter(),
                                            new ErrorResponse(
                                                    HttpStatus.FORBIDDEN.value(),
                                                    "ACCESS_DENIED",
                                                    "You are not allowed to access this resource",
                                                    request.getRequestURI(),
                                                    requestId(request)
                                            )
                                    );
                                }
                        )
                )

                /*
                 * -------------------------------------------------
                 * AUTHENTICATION PROVIDER
                 * -------------------------------------------------
                 */
                .authenticationProvider(
                        authenticationProvider()
                )

                /*
                 * -------------------------------------------------
                 * JWT FILTER
                 * -------------------------------------------------
                 *
                 * Execute our JWT filter before
                 * UsernamePasswordAuthenticationFilter.
                 */
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                /*
                 * -------------------------------------------------
                 * URL AUTHORIZATION
                 * -------------------------------------------------
                 */
                .authorizeHttpRequests(auth -> auth

                        /*
                         * -------------------------------------------------
                         * OPTIONS / CORS PREFLIGHT
                         * -------------------------------------------------
                         */
                        .requestMatchers(
                                HttpMethod.OPTIONS,
                                "/**"
                        ).permitAll()

                        // Razorpay authenticates webhooks with its own HMAC signature, not an attendee JWT.
                        .requestMatchers("/api/webhooks/razorpay").permitAll()

                        /*
                         * -------------------------------------------------
                         * PUBLIC AUTH ENDPOINTS
                         * -------------------------------------------------
                         *
                         * User does NOT need JWT to:
                         *
                         * - Register organizer
                         * - Register attendee
                         * - Login
                         */
                        .requestMatchers(
                                "/api/auth/register/organizer",
                                "/api/auth/register/attendee",
                                "/api/auth/login"
                        ).permitAll()

                        /*
                         * -------------------------------------------------
                         * PUBLIC EVENT ENDPOINTS
                         * -------------------------------------------------
                         *
                         * Anyone should be able to view
                         * published public events.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/events/public",
                                "/api/events/public/**"
                        ).permitAll()

                        /*
                         * -------------------------------------------------
                         * PUBLIC EVENT POSTER IMAGES
                         * -------------------------------------------------
                         *
                         * Event posters are stored in:
                         *
                         * uploads/events/
                         *
                         * Example:
                         *
                         * /uploads/events/abc123.png
                         *
                         * Public event pages must be able to
                         * load these images without JWT.
                         */
                        .requestMatchers(
                                HttpMethod.GET,
                                "/uploads/**"
                        ).permitAll()

                        /*
                         * -------------------------------------------------
                         * ORGANIZER ONLY
                         * -------------------------------------------------
                         *
                         * Correct URL:
                         *
                         * /api/auth/test/organizer
                         */
                        .requestMatchers(
                                "/api/auth/test/organizer"
                        ).hasRole("ORGANIZER")

                        /*
                         * -------------------------------------------------
                         * ATTENDEE ONLY
                         * -------------------------------------------------
                         */
                        .requestMatchers(
                                "/api/auth/test/attendee"
                        ).hasRole("ATTENDEE")

                        /*
                         * -------------------------------------------------
                         * SUPER ADMIN ONLY
                         * -------------------------------------------------
                         */
                        .requestMatchers(
                                "/api/auth/test/admin"
                        ).hasRole("SUPER_ADMIN")

                        /*
                         * -------------------------------------------------
                         * EVERYTHING ELSE
                         * -------------------------------------------------
                         *
                         * Every other endpoint requires
                         * authentication.
                         */
                        .anyRequest().authenticated()
                );

        return http.build();
    }

    /*
     * ---------------------------------------------------------
     * REQUEST ID
     * ---------------------------------------------------------
     */
    private String requestId(
            jakarta.servlet.http.HttpServletRequest request) {

        Object requestId =
                request.getAttribute("requestId");

        return requestId == null
                ? null
                : requestId.toString();
    }
}