package com.unipie.backend.calendar.dto;

import com.unipie.backend.calendar.enums.MeetingPollStatus;
import java.time.OffsetDateTime;
import java.util.List;

public record PollResponse(
        long pollId,
        long eventId,
        MeetingPollStatus status,
        OffsetDateTime deadlineAt,
        int durationMinutes,
        List<Slot> slots,
        List<Participant> participants,
        List<Long> mySlotIds,
        List<Recommendation> recommendations) {
    public record Slot(long timeSlotId, OffsetDateTime startAt, int availableCount) {}

    public record Participant(long userId, String name, boolean voted) {}

    public record Recommendation(
            int rank, long startTimeSlotId, OffsetDateTime startAt, OffsetDateTime endAt, int availableCount) {}
}
