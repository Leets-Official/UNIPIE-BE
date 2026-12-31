package com.unipie.backend.member.controller;

import com.unipie.backend.error.ApiResponse;
import com.unipie.backend.member.dto.ProfileResponse;
import com.unipie.backend.member.dto.UpdateProfileRequest;
import com.unipie.backend.member.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@Tag(name = "마이페이지", description = "로그인한 회원이 본인 프로필을 조회하고 수정합니다.")
@io.swagger.v3.oas.annotations.responses.ApiResponse(
        responseCode = "401",
        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
        content =
                @Content(
                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                        schema = @Schema(implementation = ApiResponse.class)))
@RestController
@RequestMapping("/api/v1/me")
public class MemberProfileController {
    private final MemberService service;

    public MemberProfileController(MemberService service) {
        this.service = service;
    }

    @Operation(
            summary = "내 프로필 조회",
            description = "로그인한 본인의 이름, 학교, 학과, 연락처와 채팅 푸시 수신 설정을 조회합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "본인의 프로필을 반환합니다."),
            })
    @GetMapping
    public ApiResponse<ProfileResponse> profile(@AuthenticationPrincipal Long memberId) {
        return ApiResponse.ok(service.profile(memberId));
    }

    @Operation(
            summary = "내 프로필 수정",
            description = "로그인한 본인의 연락처와 채팅 푸시 수신 설정 중 요청에 담긴 필드만 수정합니다. 연락처는 하이픈을 제거해 저장합니다. 빈 객체는 허용합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "204",
                        description = "프로필 수정 요청을 처리했습니다.",
                        content = @Content),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 잘못된 값이나 타입, null 또는 허용되지 않는 필드입니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PatchMapping
    public ResponseEntity<Void> update(@AuthenticationPrincipal Long memberId, @RequestBody JsonNode input) {
        service.updateProfile(memberId, UpdateProfileRequest.from(input));
        return ResponseEntity.noContent().build();
    }
}
