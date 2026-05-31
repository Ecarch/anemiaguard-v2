package com.anemiaguard.patient.shared.query;

import com.anemiaguard.patient.api.report.dto.ReporteZonaRow;

import java.time.LocalDate;
import java.util.List;

public interface ReporteZonaQuery {
    List<ReporteZonaRow> ejecutar(LocalDate desde, LocalDate hasta, String zona);
}
