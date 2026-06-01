package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

import java.time.OffsetDateTime;

public record ApiErrorResponse(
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
