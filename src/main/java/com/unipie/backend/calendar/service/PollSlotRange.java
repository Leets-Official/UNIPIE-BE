package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.dto.CreateMeetingPollRequest;
import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.entity.TimeSlot;
import com.unipie.backend.error.ApiError;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

record PollSlotRange(List<LocalDate> dates, LocalTime start, LocalTime end) {
    static PollSlotRange from(CreateMeetingPollRequest input, LocalDateTime now) {
        LocalTime start = LocalTime.parse(input.dayStartTime());
        LocalTime end = LocalTime.parse(input.dayEndTime());
        int interval = MeetingPoll.SLOT_MINUTES;
        int duration = input.durationMinutes();
        if (start.getMinute() % interval != 0
                || end.getMinute() % interval != 0
                || duration % interval != 0
                || duration > Duration.between(start, end).toMinutes()
                || !input.deadlineAt().isAfter(now)
                || input.deadlineAt().getYear() > 9999
                || input.deadlineAt().getNano() % 1_000 != 0
                || new HashSet<>(input.candidateDates()).size()
                        != input.candidateDates().size()
                || input.candidateDates().stream().anyMatch(date -> date.getYear() < 1000 || date.getYear() > 9999)) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        return new PollSlotRange(input.candidateDates().stream().sorted().toList(), start, end);
    }

    LocalDateTime startAt() {
        return dates.getFirst().atTime(start);
    }

    LocalDateTime endAt() {
        return dates.getLast().atTime(end);
    }

    List<TimeSlot> slots(long pollId) {
        return dates.stream()
                .flatMap(date -> Stream.iterate(
                                start, time -> time.isBefore(end), time -> time.plusMinutes(MeetingPoll.SLOT_MINUTES))
                        .map(time -> new TimeSlot(pollId, date.atTime(time))))
                .toList();
    }

    static List<TimeSlot> window(MeetingPoll poll, TimeSlot first, Map<LocalDateTime, TimeSlot> byStart) {
        int interval = poll.getSlotIntervalMinutes();
        int size = poll.getDurationMinutes() / interval;
        LocalDateTime startAt = first.getStartAt();
        if (!startAt.toLocalDate()
                .equals(startAt.plusMinutes(poll.getDurationMinutes() - 1L).toLocalDate())) {
            return List.of();
        }
        return Stream.iterate(startAt, start -> start.plusMinutes(interval))
                .limit(size)
                .map(byStart::get)
                .filter(java.util.Objects::nonNull)
                .toList();
    }
}
