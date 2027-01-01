package com.unipie.backend.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiException;
import com.unipie.backend.member.entity.Member;
import com.unipie.backend.member.repository.MemberRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

class AuthServiceTest {
    private static final String ID_TOKEN = "kakao-id-token";
    private static final String KAKAO_USER_ID = "1234567890";
    private static final String KAKAO = "kakao";

    private final JwtDecoder kakaoDecoder = mock(JwtDecoder.class);
    private final MemberRepository members = mock(MemberRepository.class);
    private final TokenService tokens = mock(TokenService.class);
    private final AuthService authService = new AuthService(kakaoDecoder, members, tokens);

    @Test
    void registeredMemberReceivesAccessAndRefreshTokens() {
        Member member = mock(Member.class);
        when(member.getMemberId()).thenReturn(7L);
        when(kakaoDecoder.decode(ID_TOKEN)).thenReturn(kakaoIdToken());
        when(members.findByProviderAndProviderIdAndDeletedAtIsNull(KAKAO, KAKAO_USER_ID))
                .thenReturn(Optional.of(member));
        when(tokens.issueAccessToken(7L)).thenReturn("access");
        when(tokens.issueRefreshToken(7L)).thenReturn("refresh");

        var response = authService.socialLogin(KAKAO, ID_TOKEN);

        assertThat(response.registered()).isTrue();
        assertThat(response.accessToken()).isEqualTo("access");
        assertThat(response.refreshToken()).isEqualTo("refresh");
        assertThat(response.signupToken()).isNull();
    }

    @Test
    void unregisteredUserReceivesOnlySignupTokenAndNoMemberIsCreated() {
        when(kakaoDecoder.decode(ID_TOKEN)).thenReturn(kakaoIdToken());
        when(members.findByProviderAndProviderIdAndDeletedAtIsNull(KAKAO, KAKAO_USER_ID))
                .thenReturn(Optional.empty());
        when(tokens.issueSignupToken(KAKAO, KAKAO_USER_ID)).thenReturn("signup");

        var response = authService.socialLogin(KAKAO, ID_TOKEN);

        assertThat(response.registered()).isFalse();
        assertThat(response.accessToken()).isNull();
        assertThat(response.refreshToken()).isNull();
        assertThat(response.signupToken()).isEqualTo("signup");
        verify(members, never()).save(any());
        verify(tokens, never()).issueRefreshToken(anyLong());
    }

    @Test
    void forgedOrExpiredIdTokenIsRejected() {
        when(kakaoDecoder.decode(ID_TOKEN)).thenThrow(new BadJwtException("invalid"));

        assertThatThrownBy(() -> authService.socialLogin(KAKAO, ID_TOKEN))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getError())
                .isEqualTo(ApiError.INVALID_SOCIAL_TOKEN);
    }

    @Test
    void unknownProviderIsRejectedBeforeVerifyingToken() {
        assertThatThrownBy(() -> authService.socialLogin("naver", ID_TOKEN))
                .isInstanceOf(ApiException.class)
                .extracting(exception -> ((ApiException) exception).getError())
                .isEqualTo(ApiError.UNSUPPORTED_PROVIDER);
        verifyNoInteractions(kakaoDecoder);
    }

    private static Jwt kakaoIdToken() {
        return Jwt.withTokenValue(ID_TOKEN)
                .header("alg", "RS256")
                .subject(KAKAO_USER_ID)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
    }
}
