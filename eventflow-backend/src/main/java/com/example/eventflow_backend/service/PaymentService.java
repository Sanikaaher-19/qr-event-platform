package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.payment.CreatePaymentOrderRequest;
import com.example.eventflow_backend.dto.payment.CreatePaymentOrderResponse;
import com.example.eventflow_backend.dto.payment.VerifyPaymentRequest;
import com.example.eventflow_backend.model.Payment;

public interface PaymentService {

    CreatePaymentOrderResponse createOrder(
            CreatePaymentOrderRequest request,
            String idempotencyKey,
            String authenticatedEmail
    );

    Payment verifyPayment(
            VerifyPaymentRequest request,
            String authenticatedEmail
    );

    Payment getPaymentById(
            String paymentId
    );

    Payment getPaymentByRegistrationId(
            String registrationId
    );

        void processWebhook(String payload, String signature, String eventId);
}