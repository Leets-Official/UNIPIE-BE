package com.unipie.backend.calendar.service;

import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.dto.CreateEventRequest;
import com.unipie.backend.calendar.entity.CalendarEvent;
import com.unipie.backend.calendar.entity.MeetingPoll;
import com.unipie.backend.calendar.enums.MeetingPollStatus;
import com.unipie.backend.calendar.repository.CalendarEventRepository;
import com.unipie.backend.calendar.repository.MeetingPollRepository;
import com.unipie.backend.config.ApiTemporalPolicy;
import com.unipie.backend.error.ApiError;
import com.unipie.backend.progress.repository.RoleRepository;
import com.unipie.backend.teamroom.service.TeamRoomAccessService;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CalendarService {
    private static final int MAX_CALENDAR_RANGE_DAYS = 62;

    private final CalendarEventRepository events;
    private final MeetingPollRepository polls;
    private final TeamRoomAccessService teamRoomAccess;
    private final RoleRepository roles;
    private final Clock clock;

    public CalendarService(
            CalendarEventRepository events,
            MeetingPollRepository polls,
            TeamRoomAccessService teamRoomAccess,
            RoleRepository roles,
            Clock clock) {
        this.events = events;
        this.polls = polls;
        this.teamRoomAccess = teamRoomAccess;
        this.roles = roles;
        this.clock = clock;
    }

    public CalendarResponse list(long roomId, long memberId, LocalDate from, LocalDate to) {
        long days = ChronoUnit.DAYS.between(from, to);
        if (days < 0
                || days >= MAX_CALENDAR_RANGE_DAYS
                || !ApiTemporalPolicy.fitsDate(from)
                || !ApiTemporalPolicy.fitsDate(to)) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        teamRoomAccess.requireMember(roomId, memberId, ApiError.TEAM_ROOM_NOT_FOUND);

        var scheduled = events
                .findByRoomIdAndStartAtLessThanEqualAndEndAtGreaterThanOrderByStartAtAscIdAsc(
                        roomId, ApiTemporalPolicy.endOfDay(to), from.atStartOfDay())
                .stream()
                .map(CalendarResponse.Event::from)
                .toList();
        var now = LocalDateTime.now(clock);
        var waiting = polls
                .findPollingEvents(roomId, List.of(MeetingPollStatus.COLLECTING, MeetingPollStatus.WAITING_CONFIRM))
                .stream()
                .map(poll -> new CalendarResponse.PollingEvent(
                        poll.getEventId(),
                        poll.getPollId(),
                        poll.getTitle(),
                        MeetingPoll.effectiveStatus(poll.getStatus(), poll.getDeadlineAt(), now)))
                .toList();
        var deadlines = roles.findByRoomIdAndDueDateBetweenOrderByDueDateAscRoleIdAsc(roomId, from, to).stream()
                .map(role -> new CalendarResponse.RoleDeadline(role.getRoleId(), role.getTitle(), role.getDueDate()))
                .toList();
        return new CalendarResponse(scheduled, waiting, deadlines);
    }

    @Transactional
    public CalendarResponse.EventId create(long roomId, long memberId, CreateEventRequest request) {
        var now = LocalDateTime.now(clock);
        teamRoomAccess.requireWritableMember(roomId, memberId, now, ApiError.TEAM_ROOM_NOT_FOUND);
        var event = new CalendarEvent(
                roomId,
                memberId,
                request.title(),
                request.description(),
                request.location(),
                request.startAt(),
                request.endAt(),
                now);
        return new CalendarResponse.EventId(events.save(event).getId());
    }
}
