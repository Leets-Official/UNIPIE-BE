package com.unipie.backend.notification.dto;

import java.time.LocalDateTime;
import java.util.List;

public record NotificationResponse(boolean hasUnread, List<Item> notifications, Long nextCursor) {
    public record Item(
            long notificationId,
            String type,
            long teamRoomId,
            Long targetId,
            String message,
            boolean read,
            LocalDateTime createdAt) {}

    public record Read(String type, long teamRoomId, Long targetId) {}
}
