package com.unipie.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.unipie.backend.auth.repository.RefreshTokenRepository;
import com.unipie.backend.auth.service.TokenService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidationException;

class AuthConfigTest {
    private static final String APP_KEY = "rest-api-key";

    private final AuthConfig config = new AuthConfig();
    private final SecretKey key =
            config.jwtSigningKey(new AuthProperties("test-secret-test-secret-test-secret", List.of(APP_KEY)));
    private final TokenService tokens =
            new TokenService(config.jwtEncoder(key), mock(RefreshTokenRepository.class), Clock.systemUTC());
    private final JwtDecoder accessDecoder = config.accessTokenDecoder(key);

    @Test
    void accessTokenPassesAuthFilterDecoderWithMemberIdAsSubject() {
        Jwt jwt = accessDecoder.decode(tokens.issueAccessToken(7L));

        assertThat(jwt.getSubject()).isEqualTo("7");
        assertThat(AuthConfig.memberAuthentication(jwt).getPrincipal()).isEqualTo(7L);
    }

    @Test
    void signupTokenCannotBeUsedAsAccessToken() {
        String signupToken = tokens.issueSignupToken("kakao", "1234567890");

        assertThatThrownBy(() -> accessDecoder.decode(signupToken)).isInstanceOf(JwtValidationException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        SecretKey otherKey =
                config.jwtSigningKey(new AuthProperties("other-secret-other-secret-other-secret", List.of(APP_KEY)));
        String forged = new TokenService(
                        config.jwtEncoder(otherKey), mock(RefreshTokenRepository.class), Clock.systemUTC())
                .issueAccessToken(7L);

        assertThatThrownBy(() -> accessDecoder.decode(forged)).isInstanceOf(BadJwtException.class);
    }

    @Test
    void kakaoIdTokenMustComeFromKakaoForOurApp() {
        var validator = AuthConfig.kakaoIdTokenValidator(List.of(APP_KEY));

        assertThat(validator
                        .validate(kakaoToken(AuthConfig.KAKAO_ISSUER, APP_KEY))
                        .hasErrors())
                .isFalse();
        assertThat(validator
                        .validate(kakaoToken(AuthConfig.KAKAO_ISSUER, "other-app"))
                        .hasErrors())
                .isTrue();
        assertThat(validator
                        .validate(kakaoToken("https://evil.example.com", APP_KEY))
                        .hasErrors())
                .isTrue();
    }

    private static Jwt kakaoToken(String issuer, String audience) {
        return Jwt.withTokenValue("token")
                .header("alg", "RS256")
                .issuer(issuer)
                .audience(List.of(audience))
                .subject("1234567890")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(60))
                .build();
    }
}
