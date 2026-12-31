package com.unipie.backend.calendar.controller;

import com.unipie.backend.calendar.dto.AvailabilityVoteRequest;
import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.dto.ConfirmMeetingPollRequest;
import com.unipie.backend.calendar.dto.CreateMeetingPollRequest;
import com.unipie.backend.calendar.dto.PollResponse;
import com.unipie.backend.calendar.service.MeetingPollService;
import com.unipie.backend.error.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class MeetingPollController {
    private final MeetingPollService service;

    public MeetingPollController(MeetingPollService service) {
        this.service = service;
    }

    @PostMapping("/calendar-events/{eventId}/meeting-poll")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CalendarResponse.PollId> create(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long eventId,
            @Valid @RequestBody CreateMeetingPollRequest request) {
        return ApiResponse.created(service.create(eventId, memberId, request));
    }

    @GetMapping("/meeting-polls/{pollId}")
    public ApiResponse<PollResponse> details(@AuthenticationPrincipal Long memberId, @PathVariable long pollId) {
        return ApiResponse.ok(service.details(pollId, memberId));
    }

    @PutMapping("/meeting-polls/{pollId}/availabilities/me")
    public ResponseEntity<Void> vote(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long pollId,
            @Valid @RequestBody AvailabilityVoteRequest request) {
        service.vote(pollId, memberId, request.timeSlotIds());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/meeting-polls/{pollId}/confirm")
    public ApiResponse<CalendarResponse.Confirmed> confirm(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long pollId,
            @Valid @RequestBody ConfirmMeetingPollRequest request) {
        return ApiResponse.ok(service.confirm(pollId, memberId, request.startTimeSlotId()));
    }

    @DeleteMapping("/meeting-polls/{pollId}")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal Long memberId, @PathVariable long pollId) {
        service.cancel(pollId, memberId);
        return ResponseEntity.noContent().build();
    }
}
