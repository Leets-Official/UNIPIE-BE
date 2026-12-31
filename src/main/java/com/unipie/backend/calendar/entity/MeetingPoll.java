package com.unipie.backend.calendar.entity;

import com.unipie.backend.error.ApiError;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "meeting_polls")
public class MeetingPoll {
    public static final int SLOT_MINUTES = 15;

    public enum Status {
        COLLECTING,
        WAITING_CONFIRM,
        CONFIRMED,
        CANCELLED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "meeting_poll_id")
    private Long id;

    @Column(name = "calendar_event_id")
    private long eventId;

    private LocalDateTime rangeStartAt;
    private LocalDateTime rangeEndAt;
    private LocalDateTime deadlineAt;
    private int durationMinutes;
    private int slotIntervalMinutes;
    private LocalDateTime confirmedAt;

    @Enumerated(EnumType.STRING)
    private Status status;

    private LocalDateTime createdAt;

    protected MeetingPoll() {}

    public MeetingPoll(
            long eventId,
            LocalDateTime rangeStart,
            LocalDateTime rangeEnd,
            LocalDateTime deadline,
            int durationMinutes,
            LocalDateTime now) {
        this.eventId = eventId;
        rangeStartAt = rangeStart;
        rangeEndAt = rangeEnd;
        deadlineAt = deadline;
        this.durationMinutes = durationMinutes;
        slotIntervalMinutes = SLOT_MINUTES;
        status = Status.COLLECTING;
        createdAt = now;
    }

    public long getId() {
        return id;
    }

    public long getEventId() {
        return eventId;
    }

    public LocalDateTime getDeadlineAt() {
        return deadlineAt;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public int getSlotIntervalMinutes() {
        return slotIntervalMinutes;
    }

    public Status statusAt(LocalDateTime now) {
        return effectiveStatus(status, deadlineAt, now);
    }

    public static Status effectiveStatus(Status status, LocalDateTime deadlineAt, LocalDateTime now) {
        if (status == Status.COLLECTING && !now.isBefore(deadlineAt)) {
            return Status.WAITING_CONFIRM;
        }
        return status;
    }

    public void requireOpen() {
        if (status == Status.CONFIRMED || status == Status.CANCELLED) {
            throw ApiError.POLL_CLOSED.exception();
        }
    }

    public void confirm(LocalDateTime now) {
        if (statusAt(now) != Status.WAITING_CONFIRM) {
            throw ApiError.POLL_NOT_CONFIRMABLE.exception();
        }
        status = Status.CONFIRMED;
        confirmedAt = now;
    }
}
