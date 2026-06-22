package com.agropulse.auth.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        UserProfileDto user
) {}
