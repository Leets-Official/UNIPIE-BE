package com.unipie.backend.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record PushSubscriptionRequest(
        @NotNull Platform platform,
        @NotBlank @Size(max = 512) String token,
        @Size(max = 100) String p256dh,
        @Size(max = 50) String auth) {
    public enum Platform {
        WEB,
        ANDROID,
        IOS
    }

    public record Removal(@NotBlank @Size(max = 512) String token) {}
}
