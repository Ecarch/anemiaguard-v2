package com.anemiaguard.patient.api.report;

import com.anemiaguard.patient.api.report.dto.ReporteZonaRow;
import com.anemiaguard.patient.api.report.dto.TendenciaMesRow;
import com.anemiaguard.patient.shared.query.ReporteZonaQuery;
import com.anemiaguard.patient.shared.query.ReporteTendenciaQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/reportes")
@RequiredArgsConstructor
public class ReporteZonaController {

    private final ReporteZonaQuery reporteZonaQuery;
    private final ReporteTendenciaQuery reporteTendenciaQuery;

    @GetMapping("/zona")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPERVISOR')")
    public List<ReporteZonaRow> reportePorZona(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String comunidad) {
        return reporteZonaQuery.ejecutar(desde, hasta, comunidad);
    }

    @GetMapping("/tendencia")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPERVISOR') or hasRole('MEDICO')")
    public List<TendenciaMesRow> tendenciaMensual(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String comunidad) {
        return reporteTendenciaQuery.ejecutar(desde, hasta, comunidad);
    }
}
