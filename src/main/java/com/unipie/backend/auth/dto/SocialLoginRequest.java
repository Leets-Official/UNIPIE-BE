package com.unipie.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record SocialLoginRequest(@NotBlank String idToken, String authorizationCode) {}
