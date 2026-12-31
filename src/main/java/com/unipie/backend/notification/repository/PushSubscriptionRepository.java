package com.unipie.backend.notification.repository;

import com.unipie.backend.notification.entity.PushSubscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, Long> {
    @Modifying
    @Query(value = """
            INSERT INTO push_subscriptions (member_id, platform, token, p256dh, auth)
            VALUES (:memberId, :platform, :token, :p256dh, :auth) AS incoming
            ON DUPLICATE KEY UPDATE member_id = incoming.member_id, platform = incoming.platform,
                p256dh = incoming.p256dh, auth = incoming.auth
            """, nativeQuery = true)
    void upsert(long memberId, String platform, String token, String p256dh, String auth);

    @Modifying
    @Query("DELETE FROM PushSubscription p WHERE p.memberId = :memberId AND p.token = :token")
    void deleteOwned(long memberId, String token);
}
