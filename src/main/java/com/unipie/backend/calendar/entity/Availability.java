package com.unipie.backend.calendar.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "availabilities")
public class Availability {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long availabilityId;

    private long timeSlotId;
    private long pollParticipantId;
    private LocalDateTime createdAt;

    protected Availability() {}

    public Availability(long slotId, long participantId, LocalDateTime now) {
        timeSlotId = slotId;
        pollParticipantId = participantId;
        createdAt = now;
    }

    public long getTimeSlotId() {
        return timeSlotId;
    }

    public long getPollParticipantId() {
        return pollParticipantId;
    }
}
