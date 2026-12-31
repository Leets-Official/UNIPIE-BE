package com.unipie.backend.config;

import com.unipie.backend.error.ApiError;
import com.unipie.backend.error.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;

@Configuration
@EnableWebSecurity
public class ApiSecurityConfig {

    @Bean
    SecurityFilterChain assignedApiSecurity(HttpSecurity http, ObjectMapper mapper) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.requestMatchers(
                                "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error")
                        .permitAll()
                        .requestMatchers("/api/v1/**")
                        .access((authentication, context) -> {
                            var current = authentication.get();
                            return new AuthorizationDecision(current != null
                                    && current.isAuthenticated()
                                    && current.getPrincipal() instanceof Long memberId
                                    && memberId > 0);
                        })
                        .anyRequest()
                        .denyAll())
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
