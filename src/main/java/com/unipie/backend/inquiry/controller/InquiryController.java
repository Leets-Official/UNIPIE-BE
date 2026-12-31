package com.unipie.backend.inquiry.controller;

import com.unipie.backend.error.ApiResponse;
import com.unipie.backend.inquiry.dto.CreateInquiryRequest;
import com.unipie.backend.inquiry.dto.InquiryCreatedResponse;
import com.unipie.backend.inquiry.service.InquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "문의", description = "로그인한 회원의 문의를 접수합니다.")
@RestController
@RequestMapping("/api/v1/me/inquiries")
public class InquiryController {
    private final InquiryService service;

    public InquiryController(InquiryService service) {
        this.service = service;
    }

    @Operation(
            summary = "문의 접수",
            description = "로그인한 회원의 문의 제목과 본문을 저장하고 접수 ID를 반환합니다.",
            responses = {
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "201",
                        description = "문의 접수 ID를 반환합니다."),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "400",
                        description = "INVALID_INPUT_VALUE · 제목 또는 본문의 타입이나 길이가 올바르지 않습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class))),
                @io.swagger.v3.oas.annotations.responses.ApiResponse(
                        responseCode = "401",
                        description = "UNAUTHENTICATED · 로그인한 사용자만 호출할 수 있습니다.",
                        content =
                                @Content(
                                        mediaType = MediaType.APPLICATION_JSON_VALUE,
                                        schema = @Schema(implementation = ApiResponse.class)))
            })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<InquiryCreatedResponse> create(
            @AuthenticationPrincipal Long memberId, @Valid @RequestBody CreateInquiryRequest request) {
        return ApiResponse.created(service.create(memberId, request));
    }
}
