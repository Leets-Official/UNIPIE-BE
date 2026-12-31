package com.unipie.backend.notification.controller;

import com.unipie.backend.error.ApiResponse;
import com.unipie.backend.notification.dto.NotificationResponse;
import com.unipie.backend.notification.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<NotificationResponse> list(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(service.list(memberId, cursor, size));
    }

    @PatchMapping("/{notificationId}/read")
    public ApiResponse<NotificationResponse.Read> read(
            @AuthenticationPrincipal Long memberId, @PathVariable long notificationId) {
        return ApiResponse.ok(service.read(memberId, notificationId));
    }
}
