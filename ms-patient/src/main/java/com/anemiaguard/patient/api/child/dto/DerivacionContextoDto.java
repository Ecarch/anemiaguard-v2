package com.anemiaguard.patient.api.child.dto;

import java.time.OffsetDateTime;

public record DerivacionContextoDto(
        String healthCenter,
        String status,
        OffsetDateTime referredAt,
        OffsetDateTime attendedAt
) {}
