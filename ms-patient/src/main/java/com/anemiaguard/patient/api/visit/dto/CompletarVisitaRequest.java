package com.anemiaguard.patient.api.visit.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CompletarVisitaRequest(
        @NotNull @DecimalMin("0.5") @DecimalMax("50.0") BigDecimal weightKg,
        @NotNull @DecimalMin("30.0") @DecimalMax("200.0") BigDecimal heightCm,
        String notes
) {}
