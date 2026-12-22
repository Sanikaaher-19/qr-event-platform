package com.example.eventflow_backend.service;

import com.example.eventflow_backend.exception.ResourceNotFoundException;
import com.example.eventflow_backend.model.Event;
import com.example.eventflow_backend.model.Registration;
import com.example.eventflow_backend.model.Ticket;
import com.example.eventflow_backend.repository.EventRepository;
import com.example.eventflow_backend.repository.RegistrationRepository;
import com.example.eventflow_backend.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketPdfService {
    private static final Color RED = new Color(197, 27, 32);
    private static final Color INK = new Color(21, 27, 45);
    private static final Color MUTED = new Color(105, 113, 128);
    private static final Color PALE = new Color(255, 244, 238);

    private final TicketRepository ticketRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final QrCodeService qrCodeService;

    public byte[] generateTicketPdf(String ticketId) {
        return generateTicketsPdf(List.of(ticketId));
    }

    public byte[] generateTicketsPdf(List<String> ticketIds) {
        if (ticketIds == null || ticketIds.isEmpty()) {
            throw new ResourceNotFoundException("Ticket not found");
        }

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (String ticketId : ticketIds) {
                Ticket ticket = ticketRepository.findById(ticketId)
                        .orElseThrow(() -> new ResourceNotFoundException("Ticket not found"));
                Registration registration = registrationRepository.findById(ticket.getRegistrationId())
                        .orElseThrow(() -> new ResourceNotFoundException("Registration not found"));
                Event event = eventRepository.findById(ticket.getEventId())
                        .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
                drawTicketPage(document, ticket, registration, event);
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException("Failed to generate ticket PDF", e);
        }
    }

    private void drawTicketPage(PDDocument document, Ticket ticket, Registration registration, Event event) throws IOException {
        byte[] qrImage = qrCodeService.generateQrCode(ticket.getQrToken(), 420, 420);
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);

        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            float pageWidth = PDRectangle.A4.getWidth();
            float x = 45;
            float y = 210;
            float width = pageWidth - 90;
            float height = 420;

            content.setNonStrokingColor(Color.WHITE);
            content.addRect(x, y, width, height);
            content.fill();
            content.setStrokingColor(new Color(225, 228, 234));
            content.setLineWidth(1.2f);
            content.addRect(x, y, width, height);
            content.stroke();

            content.setNonStrokingColor(RED);
            content.addRect(x, y + height - 92, width, 92);
            content.fill();
            drawText(content, "EVENTFLOW", x + 26, y + height - 39, 22, Color.WHITE, true);
            drawText(content, "DIGITAL EVENT PASS", x + 27, y + height - 63, 9, new Color(255, 213, 190), true);
            drawText(content, "ADMIT ONE", x + width - 90, y + height - 45, 9, Color.WHITE, true);

            float qrX = x + width - 166;
            float qrY = y + 58;
            content.setNonStrokingColor(PALE);
            content.addRect(qrX - 13, qrY - 13, 146, 146);
            content.fill();
            PDImageXObject qr = PDImageXObject.createFromByteArray(document, qrImage, "eventflow-qr");
            content.drawImage(qr, qrX, qrY, 120, 120);
            drawText(content, "SCAN AT ENTRY", qrX + 24, qrY - 29, 9, RED, true);

            drawText(content, safe(event.getName()), x + 27, y + height - 137, 21, INK, true);
            drawText(content, "EVENT DETAILS", x + 27, y + height - 166, 8, RED, true);
            drawText(content, "DATE", x + 27, y + height - 198, 8, MUTED, true);
            drawText(content, formatDate(event), x + 27, y + height - 218, 12, INK, true);
            drawText(content, "TIME", x + 180, y + height - 198, 8, MUTED, true);
            drawText(content, safe(String.valueOf(event.getTime())), x + 180, y + height - 218, 12, INK, true);
            drawText(content, "VENUE", x + 27, y + height - 250, 8, MUTED, true);
            drawText(content, safe(event.getLocation()), x + 27, y + height - 270, 12, INK, true);

            content.setStrokingColor(new Color(224, 226, 232));
            content.setLineDashPattern(new float[]{5, 5}, 0);
            content.moveTo(x + 20, y + 42);
            content.lineTo(x + width - 20, y + 42);
            content.stroke();
            content.setLineDashPattern(new float[]{}, 0);

            drawText(content, "ATTENDEE", x + 27, y + 22, 7, MUTED, true);
            drawText(content, safe(ticket.getHolderName() == null ? registration.getAttendeeName() : ticket.getHolderName()), x + 27, y + 8, 10, INK, true);
            drawText(content, "TICKET ID  " + safe(ticket.getTicketNumber()), x + 270, y + 15, 9, MUTED, true);

            drawText(content, "Keep this ticket ready on your phone. Entry is subject to event terms.", x + 54, y - 28, 9, MUTED, false);
            drawText(content, "EventFlow  |  Scan. Check in. Be part of it.", x + 151, y - 55, 9, RED, true);
        }
    }

    private String formatDate(Event event) {
        return event.getDate() == null
                ? "Date to be announced"
                : event.getDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
    }

    private String safe(String value) {
        if (value == null || value.isBlank()) return "Not provided";
        return value.replaceAll("[^\\x20-\\x7E]", "?");
    }

    private void drawText(PDPageContentStream content, String text, float x, float y,
                          float size, Color color, boolean bold) throws IOException {
        content.beginText();
        content.setNonStrokingColor(color);
        content.setFont(new PDType1Font(bold
                ? Standard14Fonts.FontName.HELVETICA_BOLD
                : Standard14Fonts.FontName.HELVETICA), size);
        content.newLineAtOffset(x, y);
        content.showText(safe(text));
        content.endText();
    }
}
