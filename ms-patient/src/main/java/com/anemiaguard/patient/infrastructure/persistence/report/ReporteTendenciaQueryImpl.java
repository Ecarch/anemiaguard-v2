package com.anemiaguard.patient.infrastructure.persistence.report;

import com.anemiaguard.patient.api.report.dto.TendenciaMesRow;
import com.anemiaguard.patient.shared.query.ReporteTendenciaQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class ReporteTendenciaQueryImpl implements ReporteTendenciaQuery {

    private final JdbcTemplate jdbc;

    @Override
    public List<TendenciaMesRow> ejecutar(LocalDate desde, LocalDate hasta, String comunidad) {
        return jdbc.query("""
                SELECT EXTRACT(YEAR  FROM v.visit_date)::int   AS anio,
                       EXTRACT(MONTH FROM v.visit_date)::int   AS mes,
                       COUNT(v.id)                             AS total_visitas,
                       ROUND(AVG(v.hemoglobin_gdl)::numeric, 1) AS promedio_hb,
                       SUM(CASE WHEN rc.risk_level = 'ALTO' THEN 1 ELSE 0 END) AS riesgo_alto
                FROM clinical.visits v
                JOIN clinical.children c ON c.id = v.child_id
                LEFT JOIN ia.risk_classifications rc ON rc.visit_id = v.id
                WHERE v.visit_date BETWEEN ? AND ?
                  AND (? IS NULL OR c.comunidad ILIKE ?)
                GROUP BY anio, mes
                ORDER BY anio, mes
                """,
                rowMapper(),
                Date.valueOf(desde),
                Date.valueOf(hasta),
                new SqlParameterValue(Types.VARCHAR, comunidad),
                new SqlParameterValue(Types.VARCHAR, comunidad == null ? null : "%" + comunidad + "%"));
    }

    private RowMapper<TendenciaMesRow> rowMapper() {
        return (rs, rowNum) -> new TendenciaMesRow(
                rs.getInt("anio"),
                rs.getInt("mes"),
                rs.getLong("total_visitas"),
                rs.getObject("promedio_hb") != null ? rs.getDouble("promedio_hb") : null,
                rs.getLong("riesgo_alto")
        );
    }
}
