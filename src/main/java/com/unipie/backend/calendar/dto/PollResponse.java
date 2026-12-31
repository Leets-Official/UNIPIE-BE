package com.unipie.backend.calendar.dto;

import com.unipie.backend.calendar.entity.MeetingPoll;
import java.time.LocalDateTime;
import java.util.List;

public record PollResponse(
        long pollId,
        long eventId,
        MeetingPoll.Status status,
        LocalDateTime deadlineAt,
        int durationMinutes,
        List<Slot> slots,
        List<Participant> participants,
        List<Long> mySlotIds,
        List<Recommendation> recommendations) {
    public record Slot(long timeSlotId, LocalDateTime startAt, int availableCount) {}

    public record Participant(long userId, String name, boolean voted) {}

    public record Recommendation(
            int rank, long startTimeSlotId, LocalDateTime startAt, LocalDateTime endAt, int availableCount) {}
}
