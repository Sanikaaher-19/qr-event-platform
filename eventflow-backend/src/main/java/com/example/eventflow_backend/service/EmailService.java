package com.example.eventflow_backend.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.ByteArrayResource;

import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class EmailService {


    private final JavaMailSender mailSender;


    // =========================================================
    // SEND TICKET EMAIL
    // =========================================================

    public void sendTicketEmail(
            String attendeeEmail,
            String attendeeName,
            String eventName,
            String ticketNumber,
            byte[] ticketPdf
    ) {

        try {

            // Create email

            MimeMessage message =
                    mailSender.createMimeMessage();


            // true = attachment support

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true
                    );


            // -------------------------------------------------
            // Recipient
            // -------------------------------------------------

            helper.setTo(
                    attendeeEmail
            );


            // -------------------------------------------------
            // Subject
            // -------------------------------------------------

            helper.setSubject(
                    "Your EventFlow Ticket - "
                            + eventName
            );


            // -------------------------------------------------
            // Email body
            // -------------------------------------------------

            helper.setText(
                    buildEmailBody(
                            attendeeName,
                            eventName,
                            ticketNumber
                    ),
                    false
            );


            // -------------------------------------------------
            // PDF attachment
            // -------------------------------------------------

            helper.addAttachment(
                    "event-ticket.pdf",
                    new ByteArrayResource(
                            ticketPdf
                    )
            );


            // -------------------------------------------------
            // Send email
            // -------------------------------------------------

            mailSender.send(
                    message
            );

        } catch (MessagingException e) {

            throw new RuntimeException(
                    "Failed to send ticket email",
                    e
            );
        }
    }

        public void sendEventReminderEmail(
                        String attendeeEmail,
                        String attendeeName,
                        String eventName,
                        LocalDate eventDate,
                        LocalTime eventTime,
                        String venue
        ) {
                try {
                        MimeMessage message = mailSender.createMimeMessage();
                        MimeMessageHelper helper = new MimeMessageHelper(message, false);
                        helper.setTo(attendeeEmail);
                        helper.setSubject("Reminder: " + eventName + " is coming up");
                        helper.setText("""
                                        Hello %s,

                                        This is a reminder for your upcoming event: %s.
                                        Date: %s
                                        Time: %s
                                        Venue: %s

                                        Keep your EventFlow ticket ready for check-in.

                                        EventFlow Team
                                        """.formatted(attendeeName, eventName, eventDate, eventTime, venue), false);
                        mailSender.send(message);
                } catch (MessagingException error) {
                        throw new RuntimeException("Failed to send event reminder", error);
                }
        }


    // =========================================================
    // BUILD EMAIL BODY
    // =========================================================

    private String buildEmailBody(
            String attendeeName,
            String eventName,
            String ticketNumber
    ) {

        return """
                Hello %s,

                Your registration for "%s" has been confirmed.

                Your EventFlow digital ticket has been generated successfully.

                Ticket Number: %s

                Your digital ticket is attached to this email.

                Please keep the ticket safe and present the QR code
                at the event check-in counter.

                Thank you for using EventFlow.

                Regards,
                EventFlow Team
                """.formatted(
                attendeeName,
                eventName,
                ticketNumber
        );
    }
}