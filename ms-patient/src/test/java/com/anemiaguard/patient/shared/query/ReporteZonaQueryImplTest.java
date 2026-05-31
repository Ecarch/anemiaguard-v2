package com.anemiaguard.patient.shared.query;

import com.anemiaguard.patient.api.report.dto.ReporteZonaRow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteZonaQueryImplTest {

    @Mock JdbcTemplate jdbc;
    @InjectMocks ReporteZonaQueryImpl query;

    @Test
    void ejecutar_retornaFilasPorZona() {
        var desde = LocalDate.of(2026, 1, 1);
        var hasta = LocalDate.of(2026, 12, 31);
        var expectedRow = new ReporteZonaRow("Lima Norte", 10L, 7L, 2L);

        when(jdbc.query(any(String.class), any(RowMapper.class),
                eq(desde), eq(hasta), eq(null), eq(null)))
                .thenReturn(List.of(expectedRow));

        var result = query.ejecutar(desde, hasta, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).zone()).isEqualTo("Lima Norte");
        assertThat(result.get(0).riesgoAlto()).isEqualTo(2L);
    }

    @Test
    void ejecutar_conFiltroZona_pasaZonaDobleVez() {
        var desde = LocalDate.of(2026, 1, 1);
        var hasta = LocalDate.of(2026, 6, 30);
        var zona = "Lima Sur";

        when(jdbc.query(any(String.class), any(RowMapper.class),
                eq(desde), eq(hasta), eq(zona), eq(zona)))
                .thenReturn(List.of());

        var result = query.ejecutar(desde, hasta, zona);

        assertThat(result).isEmpty();
    }
}
