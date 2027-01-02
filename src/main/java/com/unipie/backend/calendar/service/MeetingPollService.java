package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.dto.CreateMeetingPollRequest;
import com.unipie.backend.calendar.dto.PollResponse;
import com.unipie.backend.calendar.entity.Availability;
import com.unipie.backend.calendar.entity.CalendarEvent;
import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.entity.PollParticipant;
import com.unipie.backend.calendar.entity.TimeSlot;
import com.unipie.backend.calendar.repository.AvailabilityRepository;
import com.unipie.backend.calendar.repository.CalendarEventRepository;
import com.unipie.backend.calendar.repository.MeetingPollRepository;
import com.unipie.backend.calendar.repository.PollParticipantRepository;
import com.unipie.backend.calendar.repository.TimeSlotRepository;
import com.unipie.backend.config.ApiTemporalPolicy;
import com.unipie.backend.error.ApiError;
import com.unipie.backend.teamroom.service.TeamRoomAccessService;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MeetingPollService {
    private final MeetingPollRepository polls;
    private final CalendarEventRepository events;
    private final TeamRoomAccessService teamRoomAccess;
    private final TimeSlotRepository slots;
    private final PollParticipantRepository participants;
    private final AvailabilityRepository availabilities;
    private final Clock clock;

    public MeetingPollService(
            MeetingPollRepository polls,
            CalendarEventRepository events,
            TeamRoomAccessService teamRoomAccess,
            TimeSlotRepository slots,
            PollParticipantRepository participants,
            AvailabilityRepository availabilities,
            Clock clock) {
        this.polls = polls;
        this.events = events;
        this.teamRoomAccess = teamRoomAccess;
        this.slots = slots;
        this.participants = participants;
        this.availabilities = availabilities;
        this.clock = clock;
    }

    @Transactional
    public CalendarResponse.PollId create(long eventId, long memberId, CreateMeetingPollRequest input) {
        var event = events.lockById(eventId).orElseThrow(ApiError.EVENT_NOT_FOUND::exception);
        var now = LocalDateTime.now(clock);
        teamRoomAccess.requireWritableMember(event.getRoomId(), memberId, now, ApiError.EVENT_NOT_FOUND);
        event.requireCreator(memberId);
        if (event.scheduled()) {
            throw ApiError.EVENT_ALREADY_SCHEDULED.exception();
        }
        if (polls.existsByEventId(eventId)) {
            throw ApiError.POLL_ALREADY_EXISTS.exception();
        }
        var plan = MeetingPollSchedule.plan(
                        input.candidateDates(),
                        LocalTime.parse(input.dayStartTime()),
                        LocalTime.parse(input.dayEndTime()),
                        input.durationMinutes(),
                        MeetingPoll.SLOT_MINUTES,
                        input.deadlineAt(),
                        now)
                .orElseThrow(ApiError.INVALID_INPUT_VALUE::exception);
        var poll = polls.save(new MeetingPoll(
                eventId, plan.rangeStart(), plan.rangeEnd(), input.deadlineAt(), input.durationMinutes(), now));
        slots.saveAll(plan.slotStarts().stream()
                .map(startAt -> new TimeSlot(poll.getId(), startAt))
                .toList());
        participants.saveAll(teamRoomAccess.currentMemberIds(event.getRoomId()).stream()
                .map(id -> new PollParticipant(poll.getId(), id))
                .toList());
        return new CalendarResponse.PollId(poll.getId());
    }

    public PollResponse details(long pollId, long memberId) {
        var poll = polls.findById(pollId).orElseThrow(ApiError.POLL_NOT_FOUND::exception);
        var event = findPollEvent(poll);
        teamRoomAccess.requireMember(event.getRoomId(), memberId, ApiError.POLL_NOT_FOUND);

        var votes = findCurrentVotes(pollId, event.getRoomId(), memberId);
        var pollSlots = slots.findByMeetingPollIdOrderByStartAtAsc(pollId);
        var tally = toSchedule(poll, pollSlots).tally(votes.selections(), votes.viewerParticipantId());
        return toResponse(poll, event, votes.participants(), tally, LocalDateTime.now(clock));
    }

    private CurrentVotes findCurrentVotes(long pollId, long roomId, long memberId) {
        var activeMemberIds = teamRoomAccess.currentMemberIds(roomId);
        var current = activeMemberIds.isEmpty()
                ? List.<PollParticipantRepository.Participant>of()
                : participants.findByPollIdAndMemberIdIn(pollId, activeMemberIds);
        var participantIds = current.stream()
                .map(PollParticipantRepository.Participant::getId)
                .toList();
        var selections = participantIds.isEmpty()
                ? List.<MeetingPollSchedule.Vote>of()
                : availabilities.findByPollParticipantIdIn(participantIds).stream()
                        .map(choice ->
                                new MeetingPollSchedule.Vote(choice.getTimeSlotId(), choice.getPollParticipantId()))
                        .toList();
        var viewerId = current.stream()
                .filter(person -> person.getMemberId() == memberId)
                .map(PollParticipantRepository.Participant::getId)
                .findFirst();
        return new CurrentVotes(current, selections, viewerId);
    }

    private record CurrentVotes(
            List<PollParticipantRepository.Participant> participants,
            List<MeetingPollSchedule.Vote> selections,
            java.util.Optional<Long> viewerParticipantId) {}

    @Transactional
    public void vote(long pollId, long memberId, List<Long> selected) {
        var poll = lockPoll(pollId);
        var now = LocalDateTime.now(clock);
        teamRoomAccess.requireWritableMember(findPollEvent(poll).getRoomId(), memberId, now, ApiError.POLL_NOT_FOUND);
        poll.requireOpen();
        var participant = participants
                .findByMeetingPollIdAndMemberId(pollId, memberId)
                .orElseThrow(ApiError.NOT_POLL_PARTICIPANT::exception);
        if (new HashSet<>(selected).size() != selected.size()
                || !selected.isEmpty() && slots.countByMeetingPollIdAndIdIn(pollId, selected) != selected.size()) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        availabilities.deleteSelections(participant.getId());
        availabilities.saveAll(selected.stream()
                .map(id -> new Availability(id, participant.getId(), now))
                .toList());
        participant.vote(now);
    }

    @Transactional
    public CalendarResponse.Confirmed confirm(long pollId, long memberId, long slotId) {
        var poll = lockPoll(pollId);
        var event = findPollEvent(poll);
        var now = LocalDateTime.now(clock);
        teamRoomAccess.requireWritableMember(event.getRoomId(), memberId, now, ApiError.POLL_NOT_FOUND);
        event.requireCreator(memberId);
        poll.confirm(now);
        var pollSlots = slots.findByMeetingPollIdOrderByStartAtAsc(pollId);
        var window = toSchedule(poll, pollSlots)
                .windowStartingAt(slotId)
                .orElseThrow(ApiError.INVALID_INPUT_VALUE::exception);
        event.schedule(window.startAt(), window.endAt(), now);
        return new CalendarResponse.Confirmed(
                event.getId(),
                ApiTemporalPolicy.toApiOffset(window.startAt()),
                ApiTemporalPolicy.toApiOffset(window.endAt()));
    }

    @Transactional
    public void cancel(long pollId, long memberId) {
        var poll = lockPoll(pollId);
        var event = findPollEvent(poll);
        teamRoomAccess.requireWritableMember(
                event.getRoomId(), memberId, LocalDateTime.now(clock), ApiError.POLL_NOT_FOUND);
        event.requireCreator(memberId);
        poll.requireOpen();
        if (event.scheduled()) {
            throw ApiError.POLL_CLOSED.exception();
        }
        events.delete(event);
    }

    private PollResponse toResponse(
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

    private MeetingPollSchedule toSchedule(MeetingPoll poll, List<TimeSlot> pollSlots) {
        return MeetingPollSchedule.of(
                poll.getDurationMinutes(),
                poll.getSlotIntervalMinutes(),
                pollSlots.stream()
                        .map(slot -> new MeetingPollSchedule.Slot(slot.getId(), slot.getStartAt()))
                        .toList());
    }

    private MeetingPoll lockPoll(long pollId) {
        return polls.lockById(pollId).orElseThrow(ApiError.POLL_NOT_FOUND::exception);
    }

    private CalendarEvent findPollEvent(MeetingPoll poll) {
        return events.findById(poll.getEventId()).orElseThrow(ApiError.POLL_NOT_FOUND::exception);
    }
}
