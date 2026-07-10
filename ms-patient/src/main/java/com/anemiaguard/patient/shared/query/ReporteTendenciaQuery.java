package com.anemiaguard.patient.shared.query;

import com.anemiaguard.patient.api.report.dto.TendenciaMesRow;

import java.time.LocalDate;
import java.util.List;

public interface ReporteTendenciaQuery {
    List<TendenciaMesRow> ejecutar(LocalDate desde, LocalDate hasta, String comunidad);
}
