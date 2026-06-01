package com.anemiaguard.auth.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;

public record EmailVerification(
        Long id,
        Long userId,
        String email,
        String codeHash,        // SHA-256 of the 6-digit numeric code
        OffsetDateTime expiresAt,
        OffsetDateTime verifiedAt,
        OffsetDateTime createdAt
) {
    public EmailVerification {
        Objects.requireNonNull(userId, "userId required");
        Objects.requireNonNull(email, "email required");
        Objects.requireNonNull(codeHash, "codeHash required");
        Objects.requireNonNull(expiresAt, "expiresAt required");
    }

    public boolean isValid() {
        return verifiedAt == null && expiresAt.isAfter(OffsetDateTime.now());
    }

    public boolean codeMatches(String submittedCodeHash) {
        return codeHash.equals(submittedCodeHash);
    }

    public EmailVerification markVerified() {
        return new EmailVerification(id, userId, email, codeHash, expiresAt,
                OffsetDateTime.now(), createdAt);
    }
}
