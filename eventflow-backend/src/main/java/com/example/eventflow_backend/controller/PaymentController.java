package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.dto.payment.CreatePaymentOrderRequest;
import com.example.eventflow_backend.dto.payment.CreatePaymentOrderResponse;
import com.example.eventflow_backend.dto.payment.VerifyPaymentRequest;
import com.example.eventflow_backend.model.Payment;
import com.example.eventflow_backend.service.PaymentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {


    private final PaymentService paymentService;


    // =========================================================
    // CREATE RAZORPAY ORDER
    // =========================================================

    @PostMapping("/create-order")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<CreatePaymentOrderResponse> createOrder(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid
            @RequestBody
            CreatePaymentOrderRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                paymentService.createOrder(request, idempotencyKey, authentication.getName())
        );
    }


    // =========================================================
    // VERIFY PAYMENT
    // =========================================================

    @PostMapping("/verify")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<Payment> verifyPayment(
            @Valid
            @RequestBody
            VerifyPaymentRequest request,
            Authentication authentication
    ) {

        return ResponseEntity.ok(
                paymentService.verifyPayment(request, authentication.getName())
        );
    }


    // =========================================================
    // GET PAYMENT
    // =========================================================

    @GetMapping("/{paymentId}")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<Payment> getPayment(
            @PathVariable String paymentId
    ) {

        return ResponseEntity.ok(
                paymentService.getPaymentById(
                        paymentId
                )
        );
    }


    // =========================================================
    // GET PAYMENT BY REGISTRATION
    // =========================================================

    @GetMapping("/registration/{registrationId}")
    @PreAuthorize("hasRole('ATTENDEE')")
    public ResponseEntity<Payment> getPaymentByRegistration(
            @PathVariable String registrationId
    ) {

        return ResponseEntity.ok(
                paymentService.getPaymentByRegistrationId(
                        registrationId
                )
        );
    }
}