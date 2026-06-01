package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        long expiresIn,
        String tokenType
) {}
