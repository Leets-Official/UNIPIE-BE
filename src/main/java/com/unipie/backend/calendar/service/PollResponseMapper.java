package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.dto.PollResponse;
import com.unipie.backend.calendar.entity.CalendarEvent;
import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.repository.PollParticipantRepository;
import com.unipie.backend.config.ApiTemporalPolicy;
import java.time.LocalDateTime;
import java.util.List;

final class PollResponseMapper {
    private PollResponseMapper() {}

    static PollResponse toResponse(
            MeetingPoll poll,
            CalendarEvent event,
            List<PollParticipantRepository.Participant> current,
            MeetingPollSchedule.Tally tally,
            LocalDateTime now) {
        return new PollResponse(
                poll.getId(),
                event.getId(),
                poll.statusAt(now),
                ApiTemporalPolicy.toApiOffset(poll.getDeadlineAt()),
                poll.getDurationMinutes(),
                tally.slots().stream()
                        .map(slot -> new PollResponse.Slot(
                                slot.timeSlotId(),
                                ApiTemporalPolicy.toApiOffset(slot.startAt()),
                                slot.availableCount()))
                        .toList(),
                current.stream()
                        .map(person -> new PollResponse.Participant(
                                person.getMemberId(), person.getName(), person.getVotedAt() != null))
                        .toList(),
                tally.viewerSlotIds(),
                tally.recommendations().stream()
                        .map(item -> new PollResponse.Recommendation(
                                item.rank(),
                                item.startSlotId(),
                                ApiTemporalPolicy.toApiOffset(item.startAt()),
                                ApiTemporalPolicy.toApiOffset(item.endAt()),
                                item.availableCount()))
                        .toList());
    }
}
