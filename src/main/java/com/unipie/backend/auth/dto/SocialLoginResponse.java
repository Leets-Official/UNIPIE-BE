package com.unipie.backend.auth.dto;

public record SocialLoginResponse(boolean registered, String accessToken, String refreshToken, String signupToken) {

    public static SocialLoginResponse registered(String accessToken, String refreshToken) {
        return new SocialLoginResponse(true, accessToken, refreshToken, null);
    }

    public static SocialLoginResponse unregistered(String signupToken) {
        return new SocialLoginResponse(false, null, null, signupToken);
    }
}
