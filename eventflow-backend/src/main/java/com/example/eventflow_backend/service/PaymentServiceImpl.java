package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.payment.CreatePaymentOrderRequest;
import com.example.eventflow_backend.dto.payment.CreatePaymentOrderResponse;
import com.example.eventflow_backend.dto.payment.VerifyPaymentRequest;

import com.example.eventflow_backend.exception.PaymentException;
import com.example.eventflow_backend.exception.PaymentNotFoundException;
import com.example.eventflow_backend.exception.PaymentVerificationException;

import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventType;
import com.example.eventflow_backend.model.Payment;
import com.example.eventflow_backend.model.PaymentStatus;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.RegistrationStatus;
import com.example.eventflow_backend.model.WebhookEvent;

import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.PaymentRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.UserRepository;
import com.example.eventflow_backend.repository.WebhookEventRepository;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;

import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PaymentServiceImpl
        implements PaymentService {


    private final PaymentRepository paymentRepository;

    private final EventRepository eventRepository;

    private final RegistrationRepository registrationRepository;

    private final UserRepository userRepository;

    private final TicketService ticketService;

    private final TicketDeliveryService ticketDeliveryService;

        private final InventoryService inventoryService;

        private final NotificationJobService notificationJobService;

        private final MongoTemplate mongoTemplate;

        private final WebhookEventRepository webhookEventRepository;


    @Value("${razorpay.key.id}")
    private String razorpayKeyId;


    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

        @Value("${razorpay.webhook.secret:}")
        private String razorpayWebhookSecret;


    // =========================================================
    // CONSTRUCTOR
    // =========================================================

    public PaymentServiceImpl(
            PaymentRepository paymentRepository,
            EventRepository eventRepository,
            RegistrationRepository registrationRepository,
            UserRepository userRepository,
            TicketService ticketService,
            TicketDeliveryService ticketDeliveryService,
            InventoryService inventoryService,
            NotificationJobService notificationJobService,
            MongoTemplate mongoTemplate,
            WebhookEventRepository webhookEventRepository
    ) {

        this.paymentRepository =
                paymentRepository;

        this.eventRepository =
                eventRepository;

        this.registrationRepository =
                registrationRepository;

        this.userRepository =
                userRepository;

        this.ticketService =
                ticketService;

        this.ticketDeliveryService =
                ticketDeliveryService;

        this.inventoryService = inventoryService;
        this.notificationJobService = notificationJobService;
        this.mongoTemplate = mongoTemplate;
        this.webhookEventRepository = webhookEventRepository;
    }


    // =========================================================
    // CREATE RAZORPAY ORDER
    // =========================================================

    @Override
    public CreatePaymentOrderResponse createOrder(
            CreatePaymentOrderRequest request,
            String idempotencyKey,
            String authenticatedEmail
    ) {

        try {

            // =================================================
            // STEP 1
            // FIND REGISTRATION
            // =================================================

            Registration registration =
                    registrationRepository
                            .findById(
                                    request.getRegistrationId()
                            )
                            .orElseThrow(
                                    () ->
                                            new PaymentException(
                                                    "Registration not found"
                                            )
                            );

                        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 128) {
                                throw new PaymentException("A valid idempotency key is required");
                        }


            // =================================================
            // STEP 2
            // EVENT MATCH
            // =================================================

            if (
                    !registration
                            .getEventId()
                            .equals(request.getEventId())
            ) {

                throw new PaymentException(
                        "Registration does not belong to this event"
                );
            }

                        // Never trust the attendee ID supplied by the browser without matching it to the JWT subject.
                        var authenticatedUser = userRepository.findByEmail(authenticatedEmail)
                                        .orElseThrow(() -> new PaymentException("Attendee account was not found"));
                        if (!authenticatedUser.getId().equals(registration.getAttendeeId())) {
                                throw new PaymentException("Registration does not belong to the authenticated attendee");
                        }

                        Event event =
                                        eventRepository.findById(request.getEventId())
                                                        .orElseThrow(() -> new PaymentException("Event not found"));
                        if (!EventLifecycle.isRegistrationOpen(event)) {
                                throw new PaymentException(
                                                EventLifecycle.hasDatePassed(event)
                                                                ? "Checkout is closed because the event date has passed"
                                                                : "Checkout is not available for this event");
                        }

            // =================================================
            // STEP 3
            // ATTENDEE MATCH
            // =================================================

            if (
                    !registration
                            .getAttendeeId()
                            .equals(request.getAttendeeId())
            ) {

                throw new PaymentException(
                        "Registration does not belong to this attendee"
                );
            }

                        // Reusing one key returns its original order; a key can never address another attendee's checkout.
                        Payment existingAttempt = paymentRepository.findByIdempotencyKey(idempotencyKey).orElse(null);
                        if (existingAttempt != null) {
                                if (!registration.getId().equals(existingAttempt.getRegistrationId())
                                                || !registration.getAttendeeId().equals(existingAttempt.getAttendeeId())) {
                                        throw new PaymentException("Idempotency key belongs to another checkout");
                                }
                                if (existingAttempt.getRazorpayOrderId() != null) {
                                        if (existingAttempt.getStatus() == PaymentStatus.SUCCESS) return toOrderResponse(existingAttempt);
                                        if (registration.getHoldExpiresAt() != null
                                                        && !registration.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
                                                throw new PaymentException("Checkout hold has expired; register again");
                                        }
                                        return toOrderResponse(existingAttempt);
                                }
                                if (existingAttempt.getStatus() == PaymentStatus.CREATED
                                                && existingAttempt.getUpdatedAt() != null
                                                && existingAttempt.getUpdatedAt().isAfter(LocalDateTime.now().minusMinutes(2))) {
                                        throw new PaymentException("Payment order creation is in progress; retry with the same key");
                                }
                        }


            // =================================================
            // STEP 4
            // REGISTRATION MUST BE PENDING
            // =================================================

            if (
                    registration.getStatus()
                            != RegistrationStatus.PENDING
            ) {

                throw new PaymentException(
                        "This registration is not waiting for payment"
                );
            }

            // =================================================
            // STEP 5
            // FIND EVENT
            // =================================================

                        // Existing registrations are backfilled to the default GENERAL type before payment can convert their hold.
                        var ticketType = inventoryService.ensureGeneralTicketType(event);
                        if (registration.getTicketTypeId() == null) {
                                registration.setTicketTypeId(ticketType.getId());
                                registration.setUnitPriceMinor(ticketType.getPriceMinor());
                                if (registration.getHoldExpiresAt() == null && registration.getRegisteredAt() != null) {
                                        registration.setHoldExpiresAt(registration.getRegisteredAt().plusMinutes(15));
                                }
                                registrationRepository.save(registration);
                        }
                        if (registration.getHoldExpiresAt() != null
                                        && !registration.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
                                throw new PaymentException("Checkout hold has expired; register again");
                        }


            // =================================================
            // STEP 6
            // EVENT MUST BE PAID
            // =================================================

            if (
                    event.getEventType()
                            != EventType.PAID
            ) {

                throw new PaymentException(
                        "This event does not require payment"
                );
            }


            // =================================================
            // STEP 7
            // TICKET PRICE
            // =================================================

            long unitPriceMinor = registration.getUnitPriceMinor() != null
                    ? registration.getUnitPriceMinor()
                    : event.getTickitPrice() == null
                            ? 0
                            : Math.round(event.getTickitPrice() * 100);

            if (unitPriceMinor <= 0) {

                throw new PaymentException(
                        "Invalid ticket price for this event"
                );
            }


            // =================================================
            // STEP 8
            // QUANTITY
            // =================================================

            int quantity =
                    registration.getTicketQuantity() == null
                            ? 1
                            : registration.getTicketQuantity();


            if (quantity < 1) {

                throw new PaymentException(
                        "Invalid ticket quantity"
                );
            }


            // =================================================
            // STEP 9
            // TOTAL
            // =================================================

            long amountMinor = Math.multiplyExact(unitPriceMinor, quantity);
                        int amountInPaise = Math.toIntExact(amountMinor);
            double totalAmount = amountMinor / 100.0;

                        Payment payment = existingAttempt != null
                                        ? existingAttempt
                                        : paymentRepository.findByRegistrationId(registration.getId()).orElse(null);

                        if (payment != null && payment.getRazorpayOrderId() != null) {
                                return toOrderResponse(payment);
                        }
                        if (payment != null && payment.getIdempotencyKey() != null
                                        && !payment.getIdempotencyKey().equals(idempotencyKey)) {
                                throw new PaymentException("A payment order already exists for this registration");
                        }
                        if (payment == null) {
                                payment = Payment.builder()
                                                .registrationId(registration.getId())
                                                .eventId(event.getId())
                                                .attendeeId(registration.getAttendeeId())
                                                .idempotencyKey(idempotencyKey)
                                                .amount(totalAmount)
                                                .amountMinor(amountMinor)
                                                .currency("INR")
                                                .status(PaymentStatus.CREATED)
                                                .createdAt(LocalDateTime.now())
                                                .updatedAt(LocalDateTime.now())
                                                .build();
                        } else {
                                payment.setIdempotencyKey(idempotencyKey);
                                payment.setAmount(totalAmount);
                                payment.setAmountMinor(amountMinor);
                                payment.setStatus(PaymentStatus.CREATED);
                                payment.setUpdatedAt(LocalDateTime.now());
                        }

                        // Save the unique claim before the external call so parallel retries cannot create two provider orders.
                        try {
                                payment = paymentRepository.save(payment);
                        } catch (DuplicateKeyException duplicate) {
                                Payment winner = paymentRepository.findByRegistrationId(registration.getId()).orElse(null);
                                if (winner != null && winner.getRazorpayOrderId() != null) return toOrderResponse(winner);
                                throw new PaymentException("Payment order creation is in progress; retry with the same key");
                        }


            // =================================================
            // STEP 10
            // RAZORPAY CLIENT
            // =================================================

            RazorpayClient razorpayClient =
                    new RazorpayClient(
                            razorpayKeyId,
                            razorpayKeySecret
                    );


            // =================================================
            // STEP 11
            // RAZORPAY ORDER REQUEST
            // =================================================

            JSONObject orderRequest =
                    new JSONObject();


            orderRequest.put(
                    "amount",
                    amountInPaise
            );


            orderRequest.put(
                    "currency",
                    "INR"
            );


            orderRequest.put(
                    "receipt",
                    "eventflow_"
                            +
                            registration.getId()
            );


            // =================================================
            // STEP 12
            // CREATE ORDER
            // =================================================

                        Order order;
                        try {
                                order = razorpayClient.orders.create(orderRequest);
                        } catch (Exception providerFailure) {
                                payment.setStatus(PaymentStatus.FAILED);
                                payment.setUpdatedAt(LocalDateTime.now());
                                paymentRepository.save(payment);
                                throw providerFailure;
                        }


            String razorpayOrderId =
                    order.get("id");


            // =================================================
            // STEP 13
            // SAVE PAYMENT
            // =================================================

            payment.setRazorpayOrderId(razorpayOrderId);
            payment.setUpdatedAt(LocalDateTime.now());
            payment =
                    paymentRepository.save(
                            payment
                    );


            // =================================================
            // STEP 14
            // RETURN ORDER
            // =================================================

            return CreatePaymentOrderResponse
                    .builder()

                    .orderId(
                            razorpayOrderId
                    )

                    .amount(
                            totalAmount
                    )

                    .currency(
                            "INR"
                    )

                    .keyId(
                            razorpayKeyId
                    )

                    .paymentId(
                            payment.getId()
                    )

                    .build();

        } catch (PaymentException e) {

            throw e;

        } catch (Exception e) {

            e.printStackTrace();

            throw new PaymentException(
                    "Unable to create Razorpay payment order",
                    e
            );
        }
    }


    // =========================================================
    // VERIFY PAYMENT
    // =========================================================

    @Override
        @Transactional
    public Payment verifyPayment(
            VerifyPaymentRequest request,
            String authenticatedEmail
    ) {

        try {

            // =================================================
            // STEP 1
            // FIND PAYMENT
            // =================================================

            Payment payment =
                    paymentRepository
                            .findByRazorpayOrderId(
                                    request
                                            .getRazorpayOrderId()
                            )
                            .orElseThrow(
                                    () ->
                                            new PaymentNotFoundException(
                                                    "Payment not found"
                                            )
                            );

                        var authenticatedUser = userRepository.findByEmail(authenticatedEmail)
                                        .orElseThrow(() -> new PaymentVerificationException("Attendee account was not found"));
                        if (!authenticatedUser.getId().equals(payment.getAttendeeId())) {
                                throw new PaymentVerificationException("Payment does not belong to the authenticated attendee");
                        }


            // =================================================
            // STEP 2
            // REGISTRATION MATCH
            // =================================================

            if (
                    !payment
                            .getRegistrationId()
                            .equals(
                                    request.getRegistrationId()
                            )
            ) {

                throw new PaymentVerificationException(
                        "Payment does not belong to this registration"
                );
            }


            // =================================================
            // STEP 3
            // SIGNATURE
            // =================================================

            String payload =
                    request.getRazorpayOrderId()
                            +
                            "|"
                            +
                            request.getRazorpayPaymentId();


            boolean valid =
                    Utils.verifySignature(
                            payload,
                            request.getRazorpaySignature(),
                            razorpayKeySecret
                    );

            if (valid) {
                com.razorpay.Payment providerPayment = new RazorpayClient(razorpayKeyId, razorpayKeySecret)
                        .payments.fetch(request.getRazorpayPaymentId());
                long expectedAmountMinor = payment.getAmountMinor() != null
                        ? payment.getAmountMinor()
                        : Math.round(payment.getAmount() * 100);
                if (!request.getRazorpayOrderId().equals(providerPayment.get("order_id"))
                        || expectedAmountMinor != Long.parseLong(providerPayment.get("amount").toString())
                        || !"INR".equalsIgnoreCase(providerPayment.get("currency").toString())
                        || !"captured".equalsIgnoreCase(providerPayment.get("status").toString())) {
                    throw new PaymentVerificationException("Provider payment does not match the order");
                }
            }


            // =================================================
            // STEP 4
            // INVALID SIGNATURE
            // =================================================

            if (!valid) {
                throw new PaymentVerificationException(
                        "Invalid Razorpay payment signature"
                );
            }


            // =================================================
            // STEP 5
            // ALREADY SUCCESSFUL
            // =================================================

            if (
                    payment.getStatus()
                            == PaymentStatus.SUCCESS
            ) {

                return payment;
            }


            // =================================================
            // STEP 6
            // ATOMIC COMPLETION
            // =================================================
            return completeSuccessfulPayment(payment, request.getRazorpayPaymentId(), true);


        } catch (
                PaymentNotFoundException
                |
                PaymentVerificationException e
        ) {

            throw e;

        } catch (Exception e) {

            e.printStackTrace();

            throw new PaymentVerificationException(
                    "Payment verification failed"
            );
        }
    }


    // =========================================================
    // GET PAYMENT BY ID
    // =========================================================

    @Override
    public Payment getPaymentById(
            String paymentId
    ) {

        return paymentRepository
                .findById(paymentId)
                .orElseThrow(
                        () ->
                                new PaymentNotFoundException(
                                        "Payment not found with ID: "
                                                + paymentId
                                )
                );
    }

        @Transactional
        private Payment completeSuccessfulPayment(Payment payment, String providerPaymentId, boolean signatureVerified) {
                if (payment.getStatus() == PaymentStatus.SUCCESS) return payment;

                Registration preflight = registrationRepository.findById(payment.getRegistrationId())
                                .orElseThrow(() -> new PaymentVerificationException("Registration not found"));
                Event event = eventRepository.findById(payment.getEventId())
                                .orElseThrow(() -> new PaymentVerificationException("Event not found"));
                if (preflight.getTicketTypeId() == null) {
                        // Seed and link legacy pending reservations before changing their state so held counters remain accurate.
                        var type = inventoryService.ensureGeneralTicketType(event);
                        preflight.setTicketTypeId(type.getId());
                        preflight.setUnitPriceMinor(type.getPriceMinor());
                        if (preflight.getHoldExpiresAt() == null && preflight.getRegisteredAt() != null) {
                                preflight.setHoldExpiresAt(preflight.getRegisteredAt().plusMinutes(15));
                        }
                        registrationRepository.save(preflight);
                }

                LocalDateTime now = LocalDateTime.now();
                Payment claimedPayment = mongoTemplate.findAndModify(
                                Query.query(Criteria.where("id").is(payment.getId()).and("status").is(PaymentStatus.CREATED)),
                                new Update().set("status", PaymentStatus.SUCCESS)
                                                .set("razorpayPaymentId", providerPaymentId)
                                                .set("signatureVerified", signatureVerified)
                                                .set("updatedAt", now),
                                FindAndModifyOptions.options().returnNew(true),
                                Payment.class
                );
                if (claimedPayment == null) {
                        Payment current = paymentRepository.findById(payment.getId()).orElseThrow();
                        if (current.getStatus() == PaymentStatus.SUCCESS) return current;
                        throw new PaymentVerificationException("Payment is being processed; retry shortly");
                }

                Criteria holdNotExpired = new Criteria().orOperator(
                                Criteria.where("holdExpiresAt").is(null),
                                Criteria.where("holdExpiresAt").gt(now)
                );
                Registration registration = mongoTemplate.findAndModify(
                                Query.query(new Criteria().andOperator(
                                                Criteria.where("id").is(payment.getRegistrationId()),
                                                Criteria.where("status").is(RegistrationStatus.PENDING),
                                                holdNotExpired
                                )),
                                new Update().set("status", RegistrationStatus.CONFIRMED).set("updatedAt", now),
                                FindAndModifyOptions.options().returnNew(true),
                                Registration.class
                );
                if (registration == null) throw new PaymentVerificationException("Registration hold expired or was already processed");

                inventoryService.confirmHold(registration);
                List<String> holders = registration.getTicketHolders();
                if (holders == null || holders.isEmpty()) holders = List.of(registration.getAttendeeName());
                for (String holder : holders) {
                        ticketService.createTicket(registration.getId(), registration.getAttendeeEmail(), holder, registration.getAttendeePhone());
                }

                // Ticket email is committed as an outbox job with the ticket/payment transaction, never sent inline.
                notificationJobService.enqueueTicketEmail(registration);
                return claimedPayment;
        }

        @Override
        @Transactional
        public void processWebhook(String payload, String signature, String eventId) {
                verifyWebhookSignature(payload, signature);
                if (eventId == null || eventId.isBlank()) throw new PaymentVerificationException("Webhook event ID is required");
                if (webhookEventRepository.existsByProviderEventId(eventId)) return;

                JSONObject root = new JSONObject(payload);
                String eventType = root.optString("event", "");
                WebhookEvent event = webhookEventRepository.save(WebhookEvent.builder()
                                .providerEventId(eventId)
                                .eventType(eventType)
                                .status("RECEIVED")
                                .receivedAt(LocalDateTime.now())
                                .build());

                if ("payment.captured".equals(eventType)) {
                        JSONObject entity = root.getJSONObject("payload").getJSONObject("payment").getJSONObject("entity");
                        String orderId = entity.getString("order_id");
                        String providerPaymentId = entity.getString("id");
                        Payment payment = paymentRepository.findByRazorpayOrderId(orderId)
                                        .orElseThrow(() -> new PaymentVerificationException("Webhook order was not found"));
                        long expectedAmount = payment.getAmountMinor() != null
                                        ? payment.getAmountMinor()
                                        : Math.round(payment.getAmount() * 100);
                        if (entity.getLong("amount") != expectedAmount || !"INR".equalsIgnoreCase(entity.getString("currency"))) {
                                throw new PaymentVerificationException("Webhook amount or currency does not match the order");
                        }
                        completeSuccessfulPayment(payment, providerPaymentId, true);
                }

                event.setStatus("PROCESSED");
                event.setProcessedAt(LocalDateTime.now());
                webhookEventRepository.save(event);
        }

        private void verifyWebhookSignature(String payload, String signature) {
                if (razorpayWebhookSecret == null || razorpayWebhookSecret.isBlank() || signature == null || signature.isBlank()) {
                        throw new PaymentVerificationException("Webhook signature is invalid");
                }
                try {
                        Mac mac = Mac.getInstance("HmacSHA256");
                        mac.init(new SecretKeySpec(razorpayWebhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
                        byte[] expected = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
                        byte[] supplied = HexFormat.of().parseHex(signature);
                        if (!MessageDigest.isEqual(expected, supplied)) throw new PaymentVerificationException("Webhook signature is invalid");
                } catch (PaymentVerificationException error) {
                        throw error;
                } catch (Exception error) {
                        throw new PaymentVerificationException("Webhook signature is invalid");
                }
        }

        private CreatePaymentOrderResponse toOrderResponse(Payment payment) {
                if (payment.getRazorpayOrderId() == null) {
                        throw new PaymentException("Payment order creation is in progress; retry with the same key");
                }
                return CreatePaymentOrderResponse.builder()
                                .orderId(payment.getRazorpayOrderId())
                                .amount(payment.getAmount())
                                .currency(payment.getCurrency())
                                .keyId(razorpayKeyId)
                                .paymentId(payment.getId())
                                .build();
        }


    // =========================================================
    // GET PAYMENT BY REGISTRATION
    // =========================================================

    @Override
    public Payment getPaymentByRegistrationId(
            String registrationId
    ) {

        return paymentRepository
                .findByRegistrationId(
                        registrationId
                )
                .orElseThrow(
                        () ->
                                new PaymentNotFoundException(
                                        "Payment not found for registration: "
                                                + registrationId
                                )
                );
    }
}