package com.unipie.backend.calendar.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "time_slots")
public class TimeSlot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "time_slot_id")
    private Long id;

    private long meetingPollId;
    private LocalDateTime startAt;

    protected TimeSlot() {}

    public TimeSlot(long pollId, LocalDateTime startAt) {
        meetingPollId = pollId;
        this.startAt = startAt;
    }

    public long getId() {
        return id;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }
}
