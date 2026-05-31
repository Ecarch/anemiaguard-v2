package com.anemiaguard.patient.api.visit.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record SyncVisitaItem(
        @NotNull UUID syncUuid,
        @NotNull UUID childId,
        @NotNull LocalDate visitDate,
        String zone,
        String notes,
        BigDecimal weightKg,
        BigDecimal heightCm
) {}
