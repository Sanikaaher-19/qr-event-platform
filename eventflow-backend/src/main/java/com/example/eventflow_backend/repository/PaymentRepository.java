package com.example.eventflow_backend.repository;

import com.example.eventflow_backend.model.Payment;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface PaymentRepository extends MongoRepository<Payment, String> {

    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    Optional<Payment> findByRazorpayPaymentId(String razorpayPaymentId);

    Optional<Payment> findByRegistrationId(String registrationId);

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    boolean existsByRazorpayOrderId(String razorpayOrderId);
}