package com.anemiaguard.patient.api.report.dto;

public record TendenciaMesRow(
        int anio,
        int mes,
        long totalVisitas,
        Double promedioHbGdl,
        long casosRiesgoAlto
) {}
