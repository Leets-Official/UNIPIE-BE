package com.unipie.backend.calendar.entity;

import com.unipie.backend.calendar.dto.CalendarResponse.Event;
import com.unipie.backend.calendar.dto.CreateEventRequest;
import com.unipie.backend.error.ApiError;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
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

    public CalendarEvent(long roomId, long memberId, CreateEventRequest request, LocalDateTime now) {
        if (request.startAt() == null && request.endAt() != null
                || request.startAt() != null
                        && (request.endAt() == null || !request.startAt().isBefore(request.endAt()))) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        this.roomId = roomId;
        title = request.title();
        description = request.description();
        location = request.location();
        startAt = request.startAt();
        endAt = request.endAt();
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

    public void requireCreator(long memberId) {
        if (memberId != createdBy) {
            throw ApiError.NOT_EVENT_CREATOR.exception();
        }
    }

    public void schedule(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        startAt = start;
        endAt = end;
        updatedAt = now;
    }

    public Event toResponse() {
        return new Event(id, title, description, location, startAt, endAt, createdBy);
    }
}
