package com.anemiaguard.patient.api.visit.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record CreateVisitRequest(
        @NotNull UUID childId,
        LocalDate visitDate,
        BigDecimal weightKg,
        BigDecimal heightCm,
        String notes,
        UUID syncUuid,
        @Valid NutritionalDataRequest nutritionalData
) {
    public record NutritionalDataRequest(
            Boolean ironSupplementation,
            LocalDate lastSupplementDate,
            Boolean complementaryFeeding,
            Boolean diarrheaLast2w,
            Boolean parasitosis
    ) {}
}
