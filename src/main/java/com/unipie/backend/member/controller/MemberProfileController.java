package com.unipie.backend.member.controller;

import com.unipie.backend.error.ApiResponse;
import com.unipie.backend.member.dto.ProfileResponse;
import com.unipie.backend.member.dto.UpdateProfileRequest;
import com.unipie.backend.member.service.MemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/v1/me")
public class MemberProfileController {
    private final MemberService service;

    public MemberProfileController(MemberService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<ProfileResponse> profile(@AuthenticationPrincipal Long memberId) {
        return ApiResponse.ok(service.profile(memberId));
    }

    @PatchMapping
    public ResponseEntity<Void> update(@AuthenticationPrincipal Long memberId, @RequestBody JsonNode input) {
        service.updateProfile(memberId, UpdateProfileRequest.from(input));
        return ResponseEntity.noContent().build();
    }
}
