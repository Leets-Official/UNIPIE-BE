package com.unipie.backend.calendar.dto;

import com.unipie.backend.calendar.entity.CalendarEvent;
import com.unipie.backend.calendar.enums.MeetingPollStatus;
import com.unipie.backend.config.ApiTemporalPolicy;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record CalendarResponse(List<Event> events, List<PollingEvent> pollingEvents, List<RoleDeadline> roleDeadlines) {
    public record EventId(long eventId) {}

    public record PollId(long pollId) {}

    public record Event(
            long eventId,
            String title,
            String description,
            String location,
            OffsetDateTime startAt,
            OffsetDateTime endAt,
            long createdBy) {
        public static Event from(CalendarEvent event) {
            return new Event(
                    event.getId(),
                    event.getTitle(),
                    event.getDescription(),
                    event.getLocation(),
                    ApiTemporalPolicy.toApiOffset(event.getStartAt()),
                    ApiTemporalPolicy.toApiOffset(event.getEndAt()),
                    event.getCreatedBy());
        }
    }

    public record PollingEvent(long eventId, long pollId, String title, MeetingPollStatus status) {}

    public record RoleDeadline(long roleId, String title, LocalDate dueDate) {}

    public record Confirmed(long eventId, OffsetDateTime startAt, OffsetDateTime endAt) {}
}
