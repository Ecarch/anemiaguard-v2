package com.anemiaguard.auth.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;

public record OAuthAccount(
        Long id,
        Long userId,
        OAuthProvider provider,
        String providerSub,
        String providerEmail,
        String providerName,
        OffsetDateTime createdAt
) {
    public OAuthAccount {
        Objects.requireNonNull(userId, "userId required");
        Objects.requireNonNull(provider, "provider required");
        Objects.requireNonNull(providerSub, "providerSub required");
    }
}
