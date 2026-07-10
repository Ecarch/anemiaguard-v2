package com.anemiaguard.patient.api.visit.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record ResultadoIaDTO(
        UUID visitId,
        String estado,

        // Imagen
        UUID imageId,
        String storagePath,
        BigDecimal captureQualityScore,
        Boolean imageValid,

        // Evaluación visual
        BigDecimal pallorScore,
        String pallorLevel,
        BigDecimal confidenceScore,
        String confiabilidadNivel,   // "alta" | "media" | "baja" — derivado de confidenceScore
        Boolean sugerirRecaptura,    // true cuando confiabilidadNivel = "baja"
        String modelVersion,
        OffsetDateTime assessedAt,

        // Clasificación de riesgo
        UUID classificationId,
        String riskLevel,
        String justificationText,
        String recommendedAction,
        OffsetDateTime classifiedAt
) {}
