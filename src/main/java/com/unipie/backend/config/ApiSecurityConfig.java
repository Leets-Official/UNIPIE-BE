package com.unipie.backend.config;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class ApiSecurityConfig {

    @Bean
    SecurityFilterChain assignedApiSecurity(
            HttpSecurity http, ObjectMapper mapper, @Qualifier("accessTokenDecoder") JwtDecoder accessTokenDecoder) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(
                                "/api/v1/me",
                                "/api/v1/me/notifications/**",
                                "/api/v1/me/push-subscriptions",
                                "/api/v1/team-rooms/*/calendar-events",
                                "/api/v1/calendar-events/*/meeting-poll",
                                "/api/v1/meeting-polls/**")
                        .access((authentication, context) -> {
                            var current = authentication.get();
                            return new AuthorizationDecision(current.isAuthenticated()
                                    && current.getPrincipal() instanceof Long memberId
                                    && memberId > 0);
                        })
                        .anyRequest()
                        .permitAll())
                .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.decoder(accessTokenDecoder)
                                .jwtAuthenticationConverter(AuthConfig::memberAuthentication))
                        .authenticationEntryPoint(
                                (request, response, exception) -> writeUnauthenticated(response, mapper)))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(
                                (request, response, exception) -> writeUnauthenticated(response, mapper))
                        .accessDeniedHandler((request, response, exception) -> writeUnauthenticated(response, mapper)))
                .build();
    }

    private void writeUnauthenticated(HttpServletResponse response, ObjectMapper mapper) throws IOException {
        response.setStatus(ApiError.UNAUTHENTICATED.getStatus());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), ApiResponse.failure(ApiError.UNAUTHENTICATED));
    }
}
