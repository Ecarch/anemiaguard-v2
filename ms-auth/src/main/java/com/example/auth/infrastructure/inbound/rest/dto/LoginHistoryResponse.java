package com.example.auth.infrastructure.inbound.rest.dto;

import java.time.OffsetDateTime;

public record LoginHistoryResponse(
        Long id,
        String ipAddress,
        String deviceInfo,
        OffsetDateTime occurredAt
) {}
