package com.unipie.backend.notification.controller;

import com.unipie.backend.notification.dto.PushSubscriptionRequest;
import com.unipie.backend.notification.service.PushSubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/push-subscriptions")
public class PushSubscriptionController {
    private final PushSubscriptionService service;

    public PushSubscriptionController(PushSubscriptionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Void> register(
            @AuthenticationPrincipal Long memberId, @Valid @RequestBody PushSubscriptionRequest request) {
        service.register(memberId, request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> remove(
            @AuthenticationPrincipal Long memberId, @Valid @RequestBody PushSubscriptionRequest.Removal request) {
        service.remove(memberId, request.token());
        return ResponseEntity.noContent().build();
    }
}
