package com.unipie.backend.auth.service;

import com.unipie.backend.auth.entity.RefreshToken;
import com.unipie.backend.auth.repository.RefreshTokenRepository;
import com.unipie.backend.config.AuthConfig;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {
    static final Duration ACCESS_TOKEN_TTL = Duration.ofMinutes(30);
    static final Duration SIGNUP_TOKEN_TTL = Duration.ofMinutes(10);
    static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(30);
    private static final int REFRESH_TOKEN_BYTES = 32;

    private final JwtEncoder encoder;
    private final RefreshTokenRepository refreshTokens;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public TokenService(JwtEncoder encoder, RefreshTokenRepository refreshTokens, Clock clock) {
        this.encoder = encoder;
        this.refreshTokens = refreshTokens;
        this.clock = clock;
    }

    public String issueAccessToken(long memberId) {
        JwtClaimsSet claims = baseClaims(AuthConfig.ACCESS_TOKEN_TYPE, ACCESS_TOKEN_TTL)
                .subject(String.valueOf(memberId))
                .build();
        return encode(claims);
    }

    public String issueSignupToken(String provider, String providerId) {
        JwtClaimsSet claims = baseClaims(AuthConfig.SIGNUP_TOKEN_TYPE, SIGNUP_TOKEN_TTL)
                .subject(providerId)
                .claim("provider", provider)
                .build();
        return encode(claims);
    }

    // 리프레시 토큰은 JWT가 아닌 임의 문자열이고, DB에는 SHA-256 해시만 저장합니다.
    public String issueRefreshToken(long memberId) {
        byte[] bytes = new byte[REFRESH_TOKEN_BYTES];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        LocalDateTime expiresAt = LocalDateTime.now(clock).plus(REFRESH_TOKEN_TTL);
        refreshTokens.save(RefreshToken.issue(memberId, hash(token), expiresAt));
        return token;
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다.", exception);
        }
    }

    private JwtClaimsSet.Builder baseClaims(String type, Duration ttl) {
        Instant now = clock.instant();
        return JwtClaimsSet.builder().issuedAt(now).expiresAt(now.plus(ttl)).claim(AuthConfig.TOKEN_TYPE_CLAIM, type);
    }

    private String encode(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
