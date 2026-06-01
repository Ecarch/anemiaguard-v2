package com.anemiaguard.auth.infrastructure.inbound.rest.dto;

import java.time.OffsetDateTime;

public record LinkedAccountResponse(
        Long id,
        String provider,
        String providerEmail,
        String providerName,
        OffsetDateTime linkedAt
) {}
