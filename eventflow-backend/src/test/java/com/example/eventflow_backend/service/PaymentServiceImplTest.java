package com.example.eventflow_backend.service;

import com.example.eventflow_backend.dto.payment.CreatePaymentOrderRequest;
import com.example.eventflow_backend.exception.PaymentException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.EventStatus;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.User;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.PaymentRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.UserRepository;
import com.example.eventflow_backend.repository.WebhookEventRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private EventRepository eventRepository;

    @Mock
    private RegistrationRepository registrationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TicketService ticketService;

    @Mock
    private TicketDeliveryService ticketDeliveryService;

    @Mock
    private InventoryService inventoryService;

    @Mock
    private NotificationJobService notificationJobService;

    @Mock
    private MongoTemplate mongoTemplate;

    @Mock
    private WebhookEventRepository webhookEventRepository;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void createOrderRejectsCheckoutAfterTheEventDate() {
        CreatePaymentOrderRequest request =
                new CreatePaymentOrderRequest("registration1", "event1", "attendee1");
        Registration registration = Registration.builder()
                .id("registration1")
                .eventId("event1")
                .attendeeId("attendee1")
                .build();
        User attendee = new User();
        attendee.setId("attendee1");
        Event event = Event.builder()
                .id("event1")
                .date(LocalDate.now(ZoneId.of("Asia/Kolkata")).minusDays(1))
                .timeZone("Asia/Kolkata")
                .status(EventStatus.PUBLISHED)
                .build();

        when(registrationRepository.findById("registration1")).thenReturn(Optional.of(registration));
        when(userRepository.findByEmail("attendee@example.com")).thenReturn(Optional.of(attendee));
        when(eventRepository.findById("event1")).thenReturn(Optional.of(event));

        PaymentException error = assertThrows(
                PaymentException.class,
                () -> paymentService.createOrder(request, "idempotency-key", "attendee@example.com")
        );

        assertEquals("Checkout is closed because the event date has passed", error.getMessage());
        verify(paymentRepository, never()).findByIdempotencyKey(anyString());
    }
}
