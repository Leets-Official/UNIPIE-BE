package com.unipie.backend.calendar.dto;

import com.unipie.backend.calendar.entity.CalendarEvent;
import com.unipie.backend.calendar.entity.MeetingPoll;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record CalendarResponse(List<Event> events, List<PollingEvent> pollingEvents, List<RoleDeadline> roleDeadlines) {
    public record EventId(long eventId) {}

    public record PollId(long pollId) {}

    public record Event(
            long eventId,
            String title,
            String description,
            String location,
            LocalDateTime startAt,
            LocalDateTime endAt,
            long createdBy) {
        public static Event from(CalendarEvent event) {
            return new Event(
                    event.getId(),
                    event.getTitle(),
                    event.getDescription(),
                    event.getLocation(),
                    event.getStartAt(),
                    event.getEndAt(),
                    event.getCreatedBy());
        }
    }

    public record PollingEvent(long eventId, long pollId, String title, MeetingPoll.Status status) {}

    public record RoleDeadline(long roleId, String title, LocalDate dueDate) {}

    public record Confirmed(long eventId, LocalDateTime startAt, LocalDateTime endAt) {}
}
