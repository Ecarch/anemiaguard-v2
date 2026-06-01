package com.anemiaguard.auth.domain.model;

import java.util.Objects;

// Value object — par de tokens devuelto al autenticar
public record AuthTokenPair(
        String accessToken,
        String refreshToken,
        long accessTokenExpiresIn,   // segundos
        String tokenType
) {
    public AuthTokenPair {
        Objects.requireNonNull(accessToken, "accessToken required");
        Objects.requireNonNull(refreshToken, "refreshToken required");
    }

    public static AuthTokenPair of(String accessToken, String refreshToken, long expiresIn) {
        return new AuthTokenPair(accessToken, refreshToken, expiresIn, "Bearer");
    }
}
