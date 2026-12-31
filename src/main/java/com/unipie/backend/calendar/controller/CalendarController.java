package com.unipie.backend.calendar.controller;

import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.dto.CreateEventRequest;
import com.unipie.backend.calendar.service.CalendarService;
import com.unipie.backend.error.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "캘린더", description = "팀방 일정과 투표 중인 일정, 역할 마감일을 관리합니다.")
@io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
        content =
                @Content(
                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class)))
@RestController
@RequestMapping("/api/v1/team-rooms/{teamRoomId}/calendar-events")
public class CalendarController {
    private final CalendarService service;

    public CalendarController(CalendarService service) {
        this.service = service;
    }

    @Operation(
            summary = "팀방 일정 조회",
            description = "로그인한 팀원이 기간에 걸치는 일정과 역할 마감일을 조회합니다. 투표 중인 일정은 기간과 상관없이 포함합니다. 조회 기간은 양 끝 날짜를 포함해 최대 62일입니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "일정, 투표 중인 일정, 역할 마감일을 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 조회 날짜 형식 또는 범위가 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "404",
                        description = "TEAM_ROOM_NOT_FOUND · 팀방이 없거나 팀원이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @GetMapping
    public ApiResponse<CalendarResponse> list(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long teamRoomId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.ok(service.list(teamRoomId, memberId, from, to));
    }

    @Operation(
            summary = "팀방 일정 만들기",
            description = "로그인한 팀원이 일정을 만듭니다. 시작과 종료 시각은 함께 입력하거나 모두 비웁니다. 시각이 비어 있는 일정은 투표를 만든 뒤 캘린더에 나타납니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "201",
                        description = "일정 ID를 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 필수값, 길이 또는 시각 조건이 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "404",
                        description = "TEAM_ROOM_NOT_FOUND · 팀방이 없거나 팀원이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "409",
                        description = "TEAM_ROOM_CLOSED · 종료된 팀방입니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CalendarResponse.EventId> create(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long teamRoomId,
            @Valid @RequestBody CreateEventRequest request) {
        return ApiResponse.created(service.create(teamRoomId, memberId, request));
    }
}
