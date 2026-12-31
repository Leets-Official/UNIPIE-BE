package com.unipie.backend.calendar.controller;

import com.unipie.backend.calendar.dto.AvailabilityVoteRequest;
import com.unipie.backend.calendar.dto.CalendarResponse;
import com.unipie.backend.calendar.dto.ConfirmMeetingPollRequest;
import com.unipie.backend.calendar.dto.CreateMeetingPollRequest;
import com.unipie.backend.calendar.dto.PollResponse;
import com.unipie.backend.calendar.service.MeetingPollService;
import com.unipie.backend.error.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

@Tag(name = "회의 투표", description = "팀방에서 회의 투표를 만들고 가능 시간을 입력해 회의를 확정합니다.")
@io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
        content =
                @Content(
                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class)))
@RestController
@RequestMapping("/api/v1")
public class MeetingPollController {
    private static final String FORBIDDEN = "403";
    private static final String NOT_FOUND = "404";
    private static final String CONFLICT = "409";
    private static final String POLL_NOT_FOUND_DESCRIPTION = "POLL_NOT_FOUND · 투표가 없거나 팀원이 아닙니다.";

    private final MeetingPollService service;

    public MeetingPollController(MeetingPollService service) {
        this.service = service;
    }

    @Operation(
            summary = "회의 투표 만들기",
            description = "일정을 만든 로그인 팀원이 시각이 비어 있는 일정에 투표를 만듭니다. 후보 날짜를 15분 칸으로 나누고, 생성 시점의 팀원을 투표 대상자로 등록합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "201",
                        description = "회의 투표 ID를 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 후보 날짜, 시간대, 마감 시각 또는 회의 길이가 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = FORBIDDEN,
                        description = "NOT_EVENT_CREATOR · 일정을 만든 사람이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = NOT_FOUND,
                        description = "EVENT_NOT_FOUND · 일정이 없거나 팀원이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = CONFLICT,
                        description = "POLL_ALREADY_EXISTS, EVENT_ALREADY_SCHEDULED 또는 TEAM_ROOM_CLOSED",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PostMapping("/calendar-events/{eventId}/meeting-poll")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CalendarResponse.PollId> create(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long eventId,
            @Valid @RequestBody CreateMeetingPollRequest request) {
        return ApiResponse.created(service.create(eventId, memberId, request));
    }

    @Operation(
            summary = "회의 투표 현황 조회",
            description = "로그인한 팀원이 시간 칸별 인원, 투표 여부, 본인이 고른 칸과 최대 3개의 추천 시간대를 조회합니다. 팀방을 나간 팀원의 선택은 집계에서 제외합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "회의 투표 현황과 추천 시간을 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = NOT_FOUND,
                        description = POLL_NOT_FOUND_DESCRIPTION,
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @GetMapping("/meeting-polls/{pollId}")
    public ApiResponse<PollResponse> details(@AuthenticationPrincipal Long memberId, @PathVariable long pollId) {
        return ApiResponse.ok(service.details(pollId, memberId));
    }

    @Operation(
            summary = "내 가능 시간 입력",
            description = "현재 팀원인 투표 대상자가 본인의 선택을 모두 교체합니다. 빈 배열은 가능한 시간 없음으로 기록하며, 마감 후에도 회의 확정 전까지 수정할 수 있습니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "204",
                        description = "가능 시간을 저장했습니다.",
                        content = @Content),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 중복 칸이 있거나 이 투표의 칸이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = FORBIDDEN,
                        description = "NOT_POLL_PARTICIPANT · 투표 대상자가 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = NOT_FOUND,
                        description = POLL_NOT_FOUND_DESCRIPTION,
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = CONFLICT,
                        description = "POLL_CLOSED 또는 TEAM_ROOM_CLOSED",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PutMapping("/meeting-polls/{pollId}/availabilities/me")
    public ResponseEntity<Void> vote(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long pollId,
            @Valid @RequestBody AvailabilityVoteRequest request) {
        service.vote(pollId, memberId, request.timeSlotIds());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "회의 시간 확정",
            description = "일정을 만든 로그인 팀원이 마감 이후 시작 칸을 골라 회의 시간을 확정합니다. 추천이 비어 있어도 회의 길이만큼 이어지는 칸이 있으면 확정할 수 있습니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "확정된 일정 ID와 시작·종료 시각을 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 시작 칸이 올바르지 않거나 이어진 칸이 부족합니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = FORBIDDEN,
                        description = "NOT_EVENT_CREATOR · 일정을 만든 사람이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = NOT_FOUND,
                        description = POLL_NOT_FOUND_DESCRIPTION,
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = CONFLICT,
                        description = "POLL_NOT_CONFIRMABLE 또는 TEAM_ROOM_CLOSED",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PostMapping("/meeting-polls/{pollId}/confirm")
    public ApiResponse<CalendarResponse.Confirmed> confirm(
            @AuthenticationPrincipal Long memberId,
            @PathVariable long pollId,
            @Valid @RequestBody ConfirmMeetingPollRequest request) {
        return ApiResponse.ok(service.confirm(pollId, memberId, request.startTimeSlotId()));
    }

    @Operation(
            summary = "회의 투표 취소",
            description = "일정을 만든 로그인 팀원이 확정 전 투표를 취소합니다. 시간 칸, 투표 대상자, 가능 시간과 시각이 정해지지 않은 일정도 함께 삭제됩니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "204",
                        description = "회의 투표와 시각 미정 일정을 삭제했습니다.",
                        content = @Content),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = FORBIDDEN,
                        description = "NOT_EVENT_CREATOR · 일정을 만든 사람이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = NOT_FOUND,
                        description = POLL_NOT_FOUND_DESCRIPTION,
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = CONFLICT,
                        description = "POLL_CLOSED 또는 TEAM_ROOM_CLOSED",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @DeleteMapping("/meeting-polls/{pollId}")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal Long memberId, @PathVariable long pollId) {
        service.cancel(pollId, memberId);
        return ResponseEntity.noContent().build();
    }
}
