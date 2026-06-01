package com.anemiaguard.auth.domain.model;

import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Set;

public record User(
        Long id,
        String email,
        String username,
        String name,
        String avatarUrl,
        UserStatus status,
        boolean emailVerified,
        boolean mfaEnabled,
        Set<String> roles,
        OffsetDateTime createdAt
) {
    public User {
        Objects.requireNonNull(status, "status required");
        roles = roles != null ? Set.copyOf(roles) : Set.of();
    }

    public boolean isActive() {
        return status == UserStatus.ACTIVE;
    }

    public boolean canLogin() {
        // Only ACTIVE accounts can login — PENDING_APPROVAL requires admin review first
        return status == UserStatus.ACTIVE;
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    public User withStatus(UserStatus newStatus) {
        return new User(id, email, username, name, avatarUrl,
                        newStatus, emailVerified, mfaEnabled, roles, createdAt);
    }

    public User withEmailVerified() {
        return new User(id, email, username, name, avatarUrl,
                        UserStatus.PENDING_PROFILE, true, mfaEnabled, roles, createdAt);
    }

    public User withRoles(Set<String> newRoles) {
        return new User(id, email, username, name, avatarUrl,
                        status, emailVerified, mfaEnabled, newRoles, createdAt);
    }
}
