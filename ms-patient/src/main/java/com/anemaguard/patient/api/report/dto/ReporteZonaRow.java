package com.anemaguard.patient.api.report.dto;

public record ReporteZonaRow(
        String zone,
        long totalVisitas,
        long conClasificacion,
        long riesgoAlto
) {}
