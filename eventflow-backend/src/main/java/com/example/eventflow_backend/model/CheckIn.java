package com.example.eventflow_backend.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "checkins")
public class CheckIn {
    @Id
    private String id;
    private String ticketId;
    private String ticketNumber;
    private String eventId;
    private String attendeeId;
    private String attendeeName;
    private String attendeeEmail;
    private LocalDateTime checkedInAt;
    private String checkedInBy;
    private CheckInStatus status;
}
