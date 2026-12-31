package com.unipie.backend.notification.dto;

import com.unipie.backend.notification.enums.PushPlatform;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PushSubscriptionRequest(
        @NotNull PushPlatform platform,
        @NotBlank @Size(max = 512) String token,
        @Size(max = 100) String p256dh,
        @Size(max = 50) String auth) {
    public record Removal(@NotBlank @Size(max = 512) String token) {}
}
