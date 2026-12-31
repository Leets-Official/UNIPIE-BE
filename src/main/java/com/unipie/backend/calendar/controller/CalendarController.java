package com.unipie.backend.calendar.controller;

import com.unipie.backend.calendar.dto.CalendarRequest.CreateEvent;
import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.service.CalendarService;
import com.unipie.backend.error.ApiResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/team-rooms/{teamRoomId}/calendar-events")
public class CalendarController {
    private final CalendarService service;

    public CalendarController(CalendarService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<CalendarResponse> list(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long teamRoomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.ok(service.list(teamRoomId, memberId, from, to));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CalendarResponse.EventId> create(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long teamRoomId,
            @Valid @RequestBody CreateEvent request) {
        return ApiResponse.created(service.create(teamRoomId, memberId, request));
    }
}
