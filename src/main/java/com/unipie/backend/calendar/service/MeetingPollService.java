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
import com.unipie.backend.config.TimeConfig;
import com.unipie.backend.error.ApiError;
import com.unipie.backend.teamroom.repository.CalendarTeamRoomRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MeetingPollService {
    private final MeetingPollRepository polls;
    private final CalendarEventRepository events;
    private final CalendarTeamRoomRepository rooms;
    private final TimeSlotRepository slots;
    private final PollParticipantRepository participants;
    private final AvailabilityRepository availabilities;
    private final Clock clock;

    public MeetingPollService(
            MeetingPollRepository polls,
            CalendarEventRepository events,
            CalendarTeamRoomRepository rooms,
            TimeSlotRepository slots,
            PollParticipantRepository participants,
            AvailabilityRepository availabilities,
            Clock clock) {
        this.polls = polls;
        this.events = events;
        this.rooms = rooms;
        this.slots = slots;
        this.participants = participants;
        this.availabilities = availabilities;
        this.clock = clock;
    }

    @Transactional
    public CalendarResponse.PollId create(long eventId, long memberId, CreateMeetingPollRequest input) {
        var event = events.lockById(eventId).orElseThrow(ApiError.EVENT_NOT_FOUND::exception);
        var now = LocalDateTime.now(clock);
        requireWritableRoom(event, memberId, now, ApiError.EVENT_NOT_FOUND);
        requireCreator(event, memberId);
        if (event.scheduled()) {
            throw ApiError.EVENT_ALREADY_SCHEDULED.exception();
        }
        if (polls.existsByEventId(eventId)) {
            throw ApiError.POLL_ALREADY_EXISTS.exception();
        }
        var range = PollSlotRange.from(input, now);
        var poll = polls.save(new MeetingPoll(
                eventId, range.startAt(), range.endAt(), input.deadlineAt(), input.durationMinutes(), now));
        slots.saveAll(range.slots(poll.getId()));
        participants.saveAll(rooms.findCurrentMemberIds(event.getRoomId()).stream()
                .map(id -> new PollParticipant(poll.getId(), id))
                .toList());
        return new CalendarResponse.PollId(poll.getId());
    }

    public PollResponse details(long pollId, long memberId) {
        var poll = polls.findById(pollId).orElseThrow(ApiError.POLL_NOT_FOUND::exception);
        var event = findPollEvent(poll);
        rooms.findForMember(event.getRoomId(), memberId).orElseThrow(ApiError.POLL_NOT_FOUND::exception);

        var current = participants.findCurrentParticipants(pollId, event.getRoomId());
        var identities = current.stream()
                .map(PollParticipantRepository.Participant::getId)
                .toList();
        var choices =
                identities.isEmpty() ? List.<Availability>of() : availabilities.findByPollParticipantIdIn(identities);
        Map<Long, Set<Long>> votersBySlot = choices.stream()
                .collect(Collectors.groupingBy(
                        Availability::getTimeSlotId,
                        Collectors.mapping(Availability::getPollParticipantId, Collectors.toSet())));
        var myId = current.stream()
                .filter(person -> person.getMemberId() == memberId)
                .map(PollParticipantRepository.Participant::getId)
                .findFirst();
        var mySlots = choices.stream()
                .filter(choice ->
                        myId.filter(id -> id == choice.getPollParticipantId()).isPresent())
                .map(Availability::getTimeSlotId)
                .sorted()
                .toList();
        var pollSlots = slots.findByMeetingPollIdOrderByStartAtAsc(pollId);
        return new PollResponse(
                pollId,
                event.getId(),
                poll.statusAt(LocalDateTime.now(clock)),
                poll.getDeadlineAt().atOffset(TimeConfig.API_OFFSET),
                poll.getDurationMinutes(),
                pollSlots.stream()
                        .map(slot -> new PollResponse.Slot(
                                slot.getId(),
                                slot.getStartAt().atOffset(TimeConfig.API_OFFSET),
                                votersBySlot
                                        .getOrDefault(slot.getId(), Set.of())
                                        .size()))
                        .toList(),
                current.stream()
                        .map(person -> new PollResponse.Participant(
                                person.getMemberId(), person.getName(), person.getVotedAt() != null))
                        .toList(),
                mySlots,
                PollRecommendations.calculate(poll, pollSlots, indexByStart(pollSlots), votersBySlot));
    }

    @Transactional
    public void vote(long pollId, long memberId, List<Long> selected) {
        var poll = lockPoll(pollId);
        var now = LocalDateTime.now(clock);
        requireWritableRoom(findPollEvent(poll), memberId, now, ApiError.POLL_NOT_FOUND);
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
        requireWritableRoom(event, memberId, now, ApiError.POLL_NOT_FOUND);
        requireCreator(event, memberId);
        poll.confirm(now);
        var pollSlots = slots.findByMeetingPollIdOrderByStartAtAsc(pollId);
        var first = pollSlots.stream()
                .filter(slot -> slot.getId() == slotId)
                .findFirst()
                .orElseThrow(ApiError.INVALID_INPUT_VALUE::exception);
        if (PollSlotRange.window(poll, first, indexByStart(pollSlots)).size()
                != poll.getDurationMinutes() / poll.getSlotIntervalMinutes()) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        var end = first.getStartAt().plusMinutes(poll.getDurationMinutes());
        event.schedule(first.getStartAt(), end, now);
        return new CalendarResponse.Confirmed(
                event.getId(), first.getStartAt().atOffset(TimeConfig.API_OFFSET), end.atOffset(TimeConfig.API_OFFSET));
    }

    @Transactional
    public void cancel(long pollId, long memberId) {
        var poll = lockPoll(pollId);
        var event = findPollEvent(poll);
        requireWritableRoom(event, memberId, LocalDateTime.now(clock), ApiError.POLL_NOT_FOUND);
        requireCreator(event, memberId);
        poll.requireOpen();
        if (event.scheduled()) {
            throw ApiError.POLL_CLOSED.exception();
        }
        events.delete(event);
    }

    private void requireCreator(CalendarEvent event, long memberId) {
        if (event.getCreatedBy() != memberId) {
            throw ApiError.NOT_EVENT_CREATOR.exception();
        }
    }

    private MeetingPoll lockPoll(long pollId) {
        return polls.lockById(pollId).orElseThrow(ApiError.POLL_NOT_FOUND::exception);
    }

    private CalendarEvent findPollEvent(MeetingPoll poll) {
        return events.findById(poll.getEventId()).orElseThrow(ApiError.POLL_NOT_FOUND::exception);
    }

    private void requireWritableRoom(CalendarEvent event, long memberId, LocalDateTime now, ApiError missing) {
        if (rooms.findForMember(event.getRoomId(), memberId)
                .orElseThrow(missing::exception)
                .closedAt(now)) {
            throw ApiError.TEAM_ROOM_CLOSED.exception();
        }
    }

    private Map<LocalDateTime, TimeSlot> indexByStart(List<TimeSlot> pollSlots) {
        return pollSlots.stream().collect(Collectors.toMap(TimeSlot::getStartAt, Function.identity()));
    }
}
