package com.anemiaguard.shared.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String phone,
        boolean isActive,
        List<String> roles,
        OffsetDateTime createdAt
) {}
