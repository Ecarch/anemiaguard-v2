package com.anemiaguard.auth.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;

public record PasswordResetToken(
        Long id,
        Long userId,
        String tokenHash,
        OffsetDateTime expiresAt,
        OffsetDateTime usedAt,
        OffsetDateTime createdAt
) {
    public PasswordResetToken {
        Objects.requireNonNull(userId, "userId required");
        Objects.requireNonNull(tokenHash, "tokenHash required");
        Objects.requireNonNull(expiresAt, "expiresAt required");
    }

    public boolean isValid() {
        return usedAt == null && expiresAt.isAfter(OffsetDateTime.now());
    }

    public PasswordResetToken markUsed() {
        return new PasswordResetToken(id, userId, tokenHash, expiresAt,
                OffsetDateTime.now(), createdAt);
    }
}
