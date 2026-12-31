package com.unipie.backend.notification.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.member.repository.MemberRepository;
import com.unipie.backend.notification.dto.PushSubscriptionRequest;
import com.unipie.backend.notification.dto.PushSubscriptionRequest.Platform;
import com.unipie.backend.notification.repository.PushSubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class PushSubscriptionService {
    private final MemberRepository members;
    private final PushSubscriptionRepository subscriptions;

    public PushSubscriptionService(MemberRepository members, PushSubscriptionRepository subscriptions) {
        this.members = members;
        this.subscriptions = subscriptions;
    }

    @Transactional
    public void register(long memberId, PushSubscriptionRequest request) {
        boolean web = request.platform() == Platform.WEB;
        if (web) {
            if (!StringUtils.hasText(request.p256dh()) || !StringUtils.hasText(request.auth())) {
                throw ApiError.INVALID_INPUT_VALUE.exception();
            }
            WebPushEndpoint.validate(request.token());
        }
        members.lockActive(memberId).orElseThrow(ApiError.UNAUTHENTICATED::exception);
        subscriptions.upsert(
                memberId,
                request.platform().name(),
                request.token(),
                web ? request.p256dh() : null,
                web ? request.auth() : null);
    }

    @Transactional
    public void remove(long memberId, String token) {
        subscriptions.deleteOwned(memberId, token);
    }
}
