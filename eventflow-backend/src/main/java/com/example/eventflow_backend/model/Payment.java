package com.example.eventflow_backend.model;
import lombok.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {
    @Id
    private String id;

    // Which registration this payment belongs to
    private String registrationId;

    // Which event this payment belongs to
    private String eventId;

    // Attendee who made the payment
    private String attendeeId;

    // Razorpay details
    @Indexed(unique = true, sparse = true)
    private String razorpayOrderId;
    @Indexed(unique = true, sparse = true)
    private String razorpayPaymentId;
    @Indexed(unique = true, sparse = true)
    private String idempotencyKey;
    @JsonIgnore
    private String razorpaySignature;

    // Amount stored in rupees in our database
    private Double amount;

    private Long amountMinor;

    private boolean signatureVerified;

    private String currency;

    // CREATED, SUCCESS, FAILED, REFUNDED
    private PaymentStatus status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
