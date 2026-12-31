package com.unipie.backend.notification.repository;

import com.unipie.backend.notification.entity.Notification;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    Optional<Notification> findByIdAndMemberId(long id, long memberId);

    List<Notification> findByMemberIdOrderByCreatedAtDescIdDesc(long memberId, Pageable pageable);

    boolean existsByMemberIdAndReadAtIsNull(long memberId);

    @Query("""
            SELECT n FROM Notification n WHERE n.memberId = :memberId
            AND (n.createdAt < :createdAt OR (n.createdAt = :createdAt AND n.id < :id))
            ORDER BY n.createdAt DESC, n.id DESC
            """)
    List<Notification> findAfter(long memberId, LocalDateTime createdAt, long id, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM Notification n WHERE n.id = :id AND n.memberId = :memberId")
    Optional<Notification> findOwnedForUpdate(long id, long memberId);
}
