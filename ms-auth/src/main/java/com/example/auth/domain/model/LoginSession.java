package com.example.auth.domain.model;

import java.time.OffsetDateTime;

public record LoginSession(
        Long id,
        Long userId,
        String email,
        String ipAddress,
        String deviceInfo,
        OffsetDateTime occurredAt
) {}
