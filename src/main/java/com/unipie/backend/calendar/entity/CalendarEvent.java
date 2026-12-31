package com.unipie.backend.calendar.entity;

import com.unipie.backend.config.ApiTemporalPolicy;
import com.unipie.backend.error.ApiError;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

@Entity
@Table(name = "calendar_events")
public class CalendarEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "calendar_event_id")
    private Long id;

    @Column(name = "rooms_id")
    private long roomId;

    private String title;
    private String description;
    private String location;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long createdBy;

    protected CalendarEvent() {}

    public CalendarEvent(
            long roomId,
            long memberId,
            String title,
            String description,
            String location,
            LocalDateTime startAt,
            LocalDateTime endAt,
            LocalDateTime now) {
        if (startAt == null && endAt != null) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        if (startAt != null) {
            validateInterval(startAt, endAt);
        }
        if (description != null && description.getBytes(StandardCharsets.UTF_8).length > 65_535) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        this.roomId = roomId;
        this.title = title;
        this.description = description;
        this.location = location;
        this.startAt = startAt;
        this.endAt = endAt;
        createdAt = now;
        updatedAt = now;
        createdBy = memberId;
    }

    public Long getId() {
        return id;
    }

    public long getRoomId() {
        return roomId;
    }

    public String getTitle() {
        return title;
    }

    public boolean scheduled() {
        return startAt != null;
    }

    public long getCreatedBy() {
        return createdBy;
    }

    public void requireCreator(long memberId) {
        if (createdBy != memberId) {
            throw ApiError.NOT_EVENT_CREATOR.exception();
        }
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void schedule(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        validateInterval(start, end);
        startAt = start;
        endAt = end;
        updatedAt = now;
    }

    private static void validateInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null
                || end == null
                || !start.isBefore(end)
                || !ApiTemporalPolicy.fitsDateTime(start)
                || !ApiTemporalPolicy.fitsDateTime(end)) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
    }
}
