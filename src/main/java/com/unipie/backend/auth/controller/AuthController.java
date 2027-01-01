package com.unipie.backend.auth.controller;

import com.unipie.backend.auth.dto.SocialLoginRequest;
import com.unipie.backend.auth.dto.SocialLoginResponse;
import com.unipie.backend.auth.service.AuthService;
import com.unipie.backend.error.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "로그인", description = "소셜 로그인으로 로그인 토큰이나 가입 토큰을 발급합니다.")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(
            summary = "소셜 로그인",
            description = "인증 없이 호출합니다. 카카오 ID 토큰을 검증해 가입한 회원이면 액세스·리프레시 토큰을, 미가입자면 가입 토큰을 발급합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "200",
                        description = "registered로 가입 여부를 알려 줍니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · idToken이 없습니다. UNSUPPORTED_PROVIDER · 지원하지 않는 제공자입니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "401",
                        description = "INVALID_SOCIAL_TOKEN · ID 토큰의 서명·만료·대상 검증에 실패했습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PostMapping("/social/{provider}")
    public ApiResponse<SocialLoginResponse> socialLogin(
            @PathVariable String provider, @Valid @RequestBody SocialLoginRequest request) {
        return ApiResponse.ok(authService.socialLogin(provider, request.idToken()));
    }
}
