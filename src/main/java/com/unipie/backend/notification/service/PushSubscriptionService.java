package com.unipie.backend.notification.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.member.service.MemberService;
import com.unipie.backend.notification.dto.PushSubscriptionRequest;
import com.unipie.backend.notification.enums.PushPlatform;
import com.unipie.backend.notification.repository.PushSubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

@Service
public class PushSubscriptionService {
    private final MemberService members;
    private final PushSubscriptionRepository subscriptions;
    private final WebPushEndpoint webPushEndpoint;
    private final TransactionTemplate transactions;

    public PushSubscriptionService(
            MemberService members,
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
            members.requireActiveForUpdate(memberId);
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
