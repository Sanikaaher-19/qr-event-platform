package com.example.eventflow_backend.controller;

import com.example.eventflow_backend.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/webhooks/razorpay")
@RequiredArgsConstructor
public class RazorpayWebhookController {
    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<Void> receive(
            @RequestBody String rawPayload,
            @RequestHeader("X-Razorpay-Signature") String signature,
            @RequestHeader("x-razorpay-event-id") String eventId
    ) {
        try {
            paymentService.processWebhook(rawPayload, signature, eventId);
        } catch (DuplicateKeyException duplicateDelivery) {
            // Razorpay retries are acknowledged after the unique event ID has already been committed.
        }
        return ResponseEntity.ok().build();
    }
}