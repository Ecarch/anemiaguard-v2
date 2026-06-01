package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

import java.util.Set;

public record UserResponse(
        Long id,
        String email,
        String username,
        String name,
        String avatarUrl,
        String status,
        boolean emailVerified,
        boolean mfaEnabled,
        Set<String> roles
) {}
