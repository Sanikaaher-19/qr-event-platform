package com.example.eventflow_backend.service;

import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.model.Payment;
import com.example.eventflow_backend.model.PaymentStatus;
import com.example.eventflow_backend.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class RegistrationHoldWorker {
    private final MongoTemplate mongoTemplate;
    private final InventoryService inventoryService;
    private final PaymentRepository paymentRepository;

    @Scheduled(fixedDelayString = "${eventflow.jobs.hold-expiry-poll-ms:30000}")
    @Transactional
    public void releaseExpiredHolds() {
        for (int processed = 0; processed < 100; processed++) {
            LocalDateTime now = LocalDateTime.now();
            Query query = Query.query(Criteria.where("status").is(RegistrationStatus.PENDING)
                            .and("holdExpiresAt").lte(now))
                    .with(Sort.by(Sort.Direction.ASC, "holdExpiresAt"));
            Registration expired = mongoTemplate.findAndModify(
                    query,
                    new Update().set("status", RegistrationStatus.EXPIRED).set("updatedAt", now),
                    FindAndModifyOptions.options().returnNew(true),
                    Registration.class
            );
            if (expired == null) return;

            // The status transition and counter release share a transaction, so a retry cannot release seats twice.
            inventoryService.releaseHold(expired);
            paymentRepository.findByRegistrationId(expired.getId()).ifPresent(payment -> {
                if (payment.getStatus() == PaymentStatus.CREATED || payment.getStatus() == PaymentStatus.PENDING) {
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setUpdatedAt(now);
                    paymentRepository.save(payment);
                }
            });
        }
    }
}