package com.anemiaguard.patient.shared.query;

import com.anemiaguard.patient.api.report.dto.ReporteZonaRow;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReporteZonaQueryImpl implements ReporteZonaQuery {

    private final JdbcTemplate jdbc;

    @Override
    public List<ReporteZonaRow> ejecutar(LocalDate desde, LocalDate hasta, String zona) {
        return jdbc.query("""
                SELECT v.zone,
                       COUNT(v.id)                                              AS total_visitas,
                       COUNT(rc.id)                                             AS con_clasificacion,
                       SUM(CASE WHEN rc.risk_level = 'ALTO' THEN 1 ELSE 0 END) AS riesgo_alto
                FROM clinical.visits v
                LEFT JOIN ia.risk_classifications rc ON rc.visit_id = v.id
                WHERE v.visit_date BETWEEN ? AND ?
                  AND (? IS NULL OR v.zone = ?)
                GROUP BY v.zone
                ORDER BY riesgo_alto DESC
                """,
                rowMapper(),
                desde, hasta, zona, zona);
    }

    private RowMapper<ReporteZonaRow> rowMapper() {
        return (rs, rowNum) -> new ReporteZonaRow(
                rs.getString("zone"),
                rs.getLong("total_visitas"),
                rs.getLong("con_clasificacion"),
                rs.getLong("riesgo_alto")
        );
    }
}
