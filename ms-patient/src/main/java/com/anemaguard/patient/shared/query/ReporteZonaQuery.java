package com.anemaguard.patient.shared.query;

import com.anemaguard.patient.api.report.dto.ReporteZonaRow;

import java.time.LocalDate;
import java.util.List;

public interface ReporteZonaQuery {
    List<ReporteZonaRow> ejecutar(LocalDate desde, LocalDate hasta, String zona);
}
