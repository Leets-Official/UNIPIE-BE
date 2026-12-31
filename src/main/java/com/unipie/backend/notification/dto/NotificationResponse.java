package com.unipie.backend.notification.dto;

import com.unipie.backend.config.ApiTemporalPolicy;
import com.unipie.backend.notification.entity.Notification;
import java.time.OffsetDateTime;
import java.util.List;

public record NotificationResponse(boolean hasUnread, List<Item> notifications, Long nextCursor) {
    public record Item(
            long notificationId,
            String type,
            long teamRoomId,
            Long targetId,
            String message,
            boolean read,
            OffsetDateTime createdAt) {
        public static Item from(Notification notification) {
            return new Item(
                    notification.getId(),
                    notification.getType(),
                    notification.getRoomId(),
                    notification.getTargetId(),
                    notification.getMessage(),
                    notification.isRead(),
                    ApiTemporalPolicy.toApiOffset(notification.getCreatedAt()));
        }
    }

    public record Read(String type, long teamRoomId, Long targetId) {
        public static Read from(Notification notification) {
            return new Read(notification.getType(), notification.getRoomId(), notification.getTargetId());
        }
    }
}
