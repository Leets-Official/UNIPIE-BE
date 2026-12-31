package com.unipie.backend.notification.controller;

import com.unipie.backend.error.ApiResponse;
import com.unipie.backend.notification.dto.NotificationResponse;
import com.unipie.backend.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "알림함", description = "본인이 받은 알림을 조회하고 읽음 처리합니다.")
@io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
        content =
                @Content(
                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class)))
@RestController
@RequestMapping("/api/v1/me/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @Operation(
            summary = "내 알림 목록 조회",
            description =
                    "로그인한 본인의 알림을 최신순으로 조회합니다. 기본 20개, 최대 50개이며 다음 페이지는 nextCursor로 요청합니다. hasUnread는 현재 페이지 밖의 알림도 확인합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "알림 목록과 읽지 않은 알림 여부를 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · cursor 또는 size가 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @GetMapping
    public ApiResponse<NotificationResponse> list(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.list(memberId, cursor, size));
    }

    @Operation(
            summary = "내 알림 읽음 처리",
            description = "로그인한 본인의 알림을 읽음으로 바꿉니다. 이미 읽은 알림은 처음 읽은 시각을 유지하며, 저장된 알림 종류와 이동 대상을 반환합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "알림 종류, 팀방과 이동 대상 ID를 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "404",
                        description = "NOTIFICATION_NOT_FOUND · 알림이 없거나 본인의 알림이 아닙니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PatchMapping("/{notificationId}/read")
    public ApiResponse<NotificationResponse.Read> read(
            @AuthenticationPrincipal Long memberId, @PathVariable long notificationId) {
        return ApiResponse.ok(service.read(memberId, notificationId));
    }
}
