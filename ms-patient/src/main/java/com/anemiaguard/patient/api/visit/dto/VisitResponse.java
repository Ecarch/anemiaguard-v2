package com.anemiaguard.patient.api.visit.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

public record VisitResponse(
        UUID id,
        UUID childId,
        UUID promotorId,
        LocalDate visitDate,
        String status,
        BigDecimal weightKg,
        BigDecimal heightCm,
        String notes,
        BigDecimal hemoglobinGdl,
        Integer altitudeMasl,
        BigDecimal correctedHbGdl,
        boolean isSynced,
        OffsetDateTime createdAt
) {}
