package com.unipie.backend.notification.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.member.repository.MemberRepository;
import com.unipie.backend.notification.dto.PushSubscriptionRequest;
import com.unipie.backend.notification.enums.PushPlatform;
import com.unipie.backend.notification.repository.PushSubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

@Service
public class PushSubscriptionService {
    private final MemberRepository members;
    private final PushSubscriptionRepository subscriptions;
    private final WebPushEndpoint webPushEndpoint;
    private final TransactionTemplate transactions;

    public PushSubscriptionService(
            MemberRepository members,
            PushSubscriptionRepository subscriptions,
            WebPushEndpoint webPushEndpoint,
            TransactionTemplate transactions) {
        this.members = members;
        this.subscriptions = subscriptions;
        this.webPushEndpoint = webPushEndpoint;
        this.transactions = transactions;
    }

    public void register(long memberId, PushSubscriptionRequest request) {
        boolean web = request.platform() == PushPlatform.WEB;
        if (web) {
            if (!StringUtils.hasText(request.p256dh())
                    || !StringUtils.hasText(request.auth())
                    || !webPushEndpoint.isAllowed(request.token())) {
                throw ApiError.INVALID_INPUT_VALUE.exception();
            }
        }
        transactions.executeWithoutResult(status -> {
            members.lockActive(memberId).orElseThrow(ApiError.UNAUTHENTICATED::exception);
            subscriptions.upsert(
                    memberId,
                    request.platform().name(),
                    request.token(),
                    web ? request.p256dh() : null,
                    web ? request.auth() : null);
        });
    }

    @Transactional
    public void remove(long memberId, String token) {
        subscriptions.deleteOwned(memberId, token);
    }
}
