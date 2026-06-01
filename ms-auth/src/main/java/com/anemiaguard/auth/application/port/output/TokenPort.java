package com.anemiaguard.auth.application.port.output;

import com.anemiaguard.auth.domain.model.User;

import java.util.Optional;
import java.util.Set;

public interface TokenPort {

    String generateAccessToken(User user, Set<String> permissions);

    String generateRefreshToken();

    // 6-digit numeric code for email verification
    String generateVerificationCode();

    Optional<JwtPayload> extractPayload(String accessToken);

    Optional<Long> extractUserId(String accessToken);

    boolean isAccessTokenValid(String accessToken);

    // SHA-256 hash — used for refresh tokens, reset tokens, and verification codes
    String hashToken(String rawValue);
}
