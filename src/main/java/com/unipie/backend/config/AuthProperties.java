package com.unipie.backend.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("unipie.auth")
public record AuthProperties(String jwtSecret, List<String> kakaoClientIds) {}
