package com.anemiaguard.patient.api.report;

import com.anemiaguard.patient.api.report.dto.ReporteZonaRow;
import com.anemiaguard.patient.shared.query.ReporteZonaQuery;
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

    @GetMapping("/zona")
    @PreAuthorize("hasRole('ADMIN') or hasRole('SUPERVISOR')")
    public List<ReporteZonaRow> reportePorZona(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String zona) {
        return reporteZonaQuery.ejecutar(desde, hasta, zona);
    }
}
