package com.unipie.backend.member.service;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.member.dto.ProfileResponse;
import com.unipie.backend.member.dto.UpdateProfileRequest;
import com.unipie.backend.member.entity.Member;
import com.unipie.backend.member.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {
    private final MemberRepository members;

    public MemberService(MemberRepository members) {
        this.members = members;
    }

    @Transactional(readOnly = true)
    public ProfileResponse profile(long memberId) {
        return members.findByMemberIdAndDeletedAtIsNull(memberId)
                .map(ProfileResponse::from)
                .orElseThrow(ApiError.UNAUTHENTICATED::exception);
    }

    @Transactional
    public Member requireActiveForUpdate(long memberId) {
        return members.lockActive(memberId).orElseThrow(ApiError.UNAUTHENTICATED::exception);
    }

    @Transactional
    public void updateProfile(long memberId, UpdateProfileRequest request) {
        var member = requireActiveForUpdate(memberId);
        if (request.contactPhone() != null) {
            member.changePhone(request.contactPhone());
        }
        if (request.chatPushEnabled() != null) {
            member.changeChatPushSetting(request.chatPushEnabled());
        }
    }
}
