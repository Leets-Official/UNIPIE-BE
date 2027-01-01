package com.unipie.backend.auth.service;

import com.unipie.backend.auth.dto.SocialLoginResponse;
import com.unipie.backend.error.ApiError;
import com.unipie.backend.member.repository.MemberRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    static final String KAKAO = "kakao";

    private final JwtDecoder kakaoIdTokenDecoder;
    private final MemberRepository members;
    private final TokenService tokens;

    public AuthService(
            @Qualifier("kakaoIdTokenDecoder") JwtDecoder kakaoIdTokenDecoder,
            MemberRepository members,
            TokenService tokens) {
        this.kakaoIdTokenDecoder = kakaoIdTokenDecoder;
        this.members = members;
        this.tokens = tokens;
    }

    @Transactional
    public SocialLoginResponse socialLogin(String provider, String idToken) {
        if (!KAKAO.equals(provider)) {
            throw ApiError.UNSUPPORTED_PROVIDER.exception();
        }
        String providerId = verifyKakaoIdToken(idToken);
        return members.findByProviderAndProviderIdAndDeletedAtIsNull(KAKAO, providerId)
                .map(member -> SocialLoginResponse.registered(
                        tokens.issueAccessToken(member.getMemberId()), tokens.issueRefreshToken(member.getMemberId())))
                .orElseGet(() -> SocialLoginResponse.unregistered(tokens.issueSignupToken(KAKAO, providerId)));
    }

    // 서명·발급자·aud·만료 중 하나라도 틀리면 BadJwtException이 납니다. sub가 카카오 회원번호입니다.
    private String verifyKakaoIdToken(String idToken) {
        try {
            return kakaoIdTokenDecoder.decode(idToken).getSubject();
        } catch (BadJwtException exception) {
            throw ApiError.INVALID_SOCIAL_TOKEN.exception();
        }
    }
}
