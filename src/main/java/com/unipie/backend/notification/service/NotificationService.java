package com.unipie.backend.notification.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.notification.dto.NotificationResponse;
import com.unipie.backend.notification.dto.NotificationResponse.Item;
import com.unipie.backend.notification.dto.NotificationResponse.Read;
import com.unipie.backend.notification.entity.Notification;
import com.unipie.backend.notification.repository.NotificationRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NotificationService {
    private final NotificationRepository repository;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public NotificationResponse list(long memberId, Long cursor, int size) {
        if (size < 1 || size > 50 || cursor != null && cursor < 1) {
            throw ApiError.INVALID_INPUT_VALUE.exception();
        }
        var page = PageRequest.of(0, size + 1);
        List<Notification> rows;
        if (cursor == null) {
            rows = repository.findByMemberIdOrderByCreatedAtDescIdDesc(memberId, page);
        } else {
            var boundary = repository
                    .findByIdAndMemberId(cursor, memberId)
                    .orElseThrow(ApiError.INVALID_INPUT_VALUE::exception);
            rows = repository.findAfter(memberId, boundary.getCreatedAt(), cursor, page);
        }
        Long nextCursor = rows.size() > size ? rows.get(size - 1).getId() : null;
        return new NotificationResponse(
                repository.existsByMemberIdAndReadAtIsNull(memberId),
                rows.stream()
                        .limit(size)
                        .map(notification -> Item.from(notification, clock.getZone()))
                        .toList(),
                nextCursor);
    }

    @Transactional
    public NotificationResponse.Read read(long memberId, long notificationId) {
        var notification = repository
                .findOwnedForUpdate(notificationId, memberId)
                .orElseThrow(ApiError.NOTIFICATION_NOT_FOUND::exception);
        notification.markRead(LocalDateTime.now(clock));
        return Read.from(notification);
    }
}
