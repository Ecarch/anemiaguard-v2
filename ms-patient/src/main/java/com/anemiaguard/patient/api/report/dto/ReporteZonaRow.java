package com.anemiaguard.patient.api.report.dto;

public record ReporteZonaRow(
        String comunidad,
        long totalVisitas,
        long conClasificacion,
        long riesgoAlto
) {}
