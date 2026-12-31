package com.unipie.backend.config;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class ApiSecurityConfig {

    @Bean
    SecurityFilterChain assignedApiSecurity(HttpSecurity http, ObjectMapper mapper) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(
                                "/api/v1/me",
                                "/api/v1/me/notifications/**",
                                "/api/v1/me/push-subscriptions",
                                "/api/v1/team-rooms/*/calendar-events",
                                "/api/v1/calendar-events/*/meeting-poll",
                                "/api/v1/meeting-polls/**")
                        .access((authentication, context) ->
                                new org.springframework.security.authorization.AuthorizationDecision(
                                        authentication.get().getPrincipal() instanceof Long memberId && memberId > 0))
                        .anyRequest()
                        .permitAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint((request, response, exception) -> {
                            response.setStatus(ApiError.UNAUTHENTICATED.getStatus());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            mapper.writeValue(
                                    response.getOutputStream(), ApiResponse.failure(ApiError.UNAUTHENTICATED));
                        })
                        .accessDeniedHandler((request, response, exception) -> {
                            response.setStatus(ApiError.UNAUTHENTICATED.getStatus());
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            mapper.writeValue(
                                    response.getOutputStream(), ApiResponse.failure(ApiError.UNAUTHENTICATED));
                        }))
                .build();
    }
}
