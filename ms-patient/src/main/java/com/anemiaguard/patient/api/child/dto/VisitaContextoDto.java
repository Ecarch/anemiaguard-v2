package com.anemiaguard.patient.api.child.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record VisitaContextoDto(
        UUID visitId,
        LocalDate visitDate,
        BigDecimal hemoglobinGdl,
        BigDecimal correctedHbGdl,
        BigDecimal weightKg,
        BigDecimal heightCm,
        String status,
        String pallorLevel,
        String confiabilidadNivel,
        String riskLevel,
        String recommendedAction
) {}
