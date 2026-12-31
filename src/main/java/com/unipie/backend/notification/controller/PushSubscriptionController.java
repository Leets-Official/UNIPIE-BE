package com.unipie.backend.notification.controller;

import com.unipie.backend.error.ApiResponse;
import com.unipie.backend.notification.dto.PushSubscriptionRequest;
import com.unipie.backend.notification.service.PushSubscriptionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "푸시 구독", description = "계정별 웹 푸시 구독과 앱 푸시 토큰을 관리합니다.")
@io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
        content =
                @Content(
                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class)))
@RestController
@RequestMapping("/api/v1/me/push-subscriptions")
public class PushSubscriptionController {
    private final PushSubscriptionService service;

    public PushSubscriptionController(PushSubscriptionService service) {
        this.service = service;
    }

    @Operation(
            summary = "푸시 구독 등록",
            description = "로그인한 계정에 웹 엔드포인트 또는 앱 FCM 토큰을 등록합니다. 같은 토큰은 갱신하고, 다른 계정에 연결돼 있으면 현재 계정으로 옮깁니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "204",
                        description = "푸시 구독을 저장했습니다.",
                        content = @Content),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 플랫폼, 토큰 또는 웹 푸시 구독 정보가 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PostMapping
    public ResponseEntity<Void> register(
            @AuthenticationPrincipal Long memberId, @Valid @RequestBody PushSubscriptionRequest request) {
        service.register(memberId, request);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "푸시 구독 해제",
            description = "로그인한 본인의 푸시 구독만 삭제합니다. 본인에게 연결된 토큰이 없어도 성공합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "204",
                        description = "푸시 구독 해제 요청을 처리했습니다.",
                        content = @Content),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 삭제할 토큰이 없거나 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @DeleteMapping
    public ResponseEntity<Void> remove(
            @AuthenticationPrincipal Long memberId, @Valid @RequestBody PushSubscriptionRequest.Removal request) {
        service.remove(memberId, request.token());
        return ResponseEntity.noContent().build();
    }
}
