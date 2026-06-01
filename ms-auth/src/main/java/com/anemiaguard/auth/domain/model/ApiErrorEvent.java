package com.anemiaguard.auth.domain.model;

import java.time.OffsetDateTime;

public record ApiErrorEvent(
        Long id,
        Long userId,
        String path,
        String method,
        int statusCode,
        String errorCode,
        String message,
        String ipAddress,
        OffsetDateTime occurredAt
) {}
