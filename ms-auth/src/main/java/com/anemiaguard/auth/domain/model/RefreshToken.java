package com.anemiaguard.auth.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;

public record RefreshToken(
        Long id,
        Long userId,
        String tokenHash,
        String deviceInfo,
        String ipAddress,
        OffsetDateTime expiresAt,
        OffsetDateTime usedAt,
        OffsetDateTime revokedAt,
        String revokeReason,
        OffsetDateTime createdAt
) {
    public RefreshToken {
        Objects.requireNonNull(userId, "userId required");
        Objects.requireNonNull(tokenHash, "tokenHash required");
        Objects.requireNonNull(expiresAt, "expiresAt required");
    }

    public boolean isValid() {
        return usedAt == null
            && revokedAt == null
            && expiresAt.isAfter(OffsetDateTime.now());
    }

    public RefreshToken markUsed() {
        return new RefreshToken(id, userId, tokenHash, deviceInfo, ipAddress,
                                expiresAt, OffsetDateTime.now(), revokedAt, revokeReason, createdAt);
    }

    public RefreshToken revoke(String reason) {
        return new RefreshToken(id, userId, tokenHash, deviceInfo, ipAddress,
                                expiresAt, usedAt, OffsetDateTime.now(), reason, createdAt);
    }
}
