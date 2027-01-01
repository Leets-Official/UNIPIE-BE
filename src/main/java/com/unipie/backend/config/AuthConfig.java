package com.unipie.backend.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

@Configuration
@EnableConfigurationProperties(AuthProperties.class)
public class AuthConfig {
    public static final String TOKEN_TYPE_CLAIM = "type";
    public static final String ACCESS_TOKEN_TYPE = "access";
    public static final String SIGNUP_TOKEN_TYPE = "signup";

    static final String KAKAO_ISSUER = "https://kauth.kakao.com";
    static final String KAKAO_JWK_SET_URI = "https://kauth.kakao.com/.well-known/jwks.json";
    private static final int MIN_SECRET_BYTES = 32;

    @Bean
    SecretKey jwtSigningKey(AuthProperties properties) {
        byte[] secret = properties.jwtSecret().getBytes(StandardCharsets.UTF_8);
        if (secret.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET은 32바이트 이상이어야 합니다.");
        }
        return new SecretKeySpec(secret, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSigningKey));
    }

    // 인증 필터가 쓰는 디코더: 우리 서버가 서명했고, 종류가 access인 토큰만 통과시킵니다.
    @Bean
    JwtDecoder accessTokenDecoder(SecretKey jwtSigningKey) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(tokenTypeValidator(ACCESS_TOKEN_TYPE));
        return decoder;
    }

    // 카카오 ID 토큰 디코더: 카카오 공개키로 서명을, 발급자·대상(aud)·만료를 확인합니다.
    @Bean
    JwtDecoder kakaoIdTokenDecoder(AuthProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(KAKAO_JWK_SET_URI)
                .jwsAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(kakaoIdTokenValidator(properties.kakaoClientIds()));
        return decoder;
    }

    static OAuth2TokenValidator<Jwt> tokenTypeValidator(String type) {
        return new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefault(), new JwtClaimValidator<String>(TOKEN_TYPE_CLAIM, type::equals));
    }

    static OAuth2TokenValidator<Jwt> kakaoIdTokenValidator(List<String> clientIds) {
        OAuth2TokenValidator<Jwt> audience = new JwtClaimValidator<List<String>>(
                JwtClaimNames.AUD, aud -> aud != null && aud.stream().anyMatch(clientIds::contains));
        return new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(KAKAO_ISSUER), audience);
    }

    // access 토큰의 sub(회원 ID)를 Long principal로 바꿔 @AuthenticationPrincipal Long memberId로 받게 합니다.
    static AbstractAuthenticationToken memberAuthentication(Jwt jwt) {
        return new UsernamePasswordAuthenticationToken(Long.valueOf(jwt.getSubject()), null, List.of());
    }
}
