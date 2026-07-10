package com.anemiaguard.patient.api.report;

import com.anemiaguard.patient.shared.query.ReporteTendenciaQuery;
import com.anemiaguard.patient.shared.query.ReporteZonaQuery;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReporteZonaController.class)
@ActiveProfiles("test")
@TestPropertySource(properties = "jwt.secret=test-only-secret-for-rbac-tests-ok")
class ReporteZonaControllerRbacTest {

    @Autowired MockMvc mockMvc;

    @MockBean ReporteZonaQuery reporteZonaQuery;
    @MockBean ReporteTendenciaQuery reporteTendenciaQuery;

    private static final String DESDE = "2025-01-01";
    private static final String HASTA = "2025-12-31";

    private static ResultMatcher notForbidden() {
        return result -> assertThat(result.getResponse().getStatus())
                .as("Expected NOT 403").isNotEqualTo(403);
    }

    // ─── GET /reportes/zona — ADMIN|SUPERVISOR; MEDICO+PROMOTOR+READONLY → 403 ─

    @ParameterizedTest(name = "GET /reportes/zona — {0} → 403")
    @ValueSource(strings = {"MEDICO", "PROMOTOR", "READONLY"})
    void reporteZona_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(get("/api/v1/reportes/zona")
                        .param("desde", DESDE).param("hasta", HASTA)
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /reportes/zona — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR"})
    void reporteZona_rolesAutorizados_notForbidden(String role) throws Exception {
        when(reporteZonaQuery.ejecutar(any(LocalDate.class), any(LocalDate.class), any()))
                .thenReturn(java.util.List.of());
        mockMvc.perform(get("/api/v1/reportes/zona")
                        .param("desde", DESDE).param("hasta", HASTA)
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /reportes/tendencia — ADMIN|SUPERVISOR|MEDICO; PROMOTOR+READONLY → 403

    @ParameterizedTest(name = "GET /reportes/tendencia — {0} → 403")
    @ValueSource(strings = {"PROMOTOR", "READONLY"})
    void tendencia_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(get("/api/v1/reportes/tendencia")
                        .param("desde", DESDE).param("hasta", HASTA)
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /reportes/tendencia — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO"})
    void tendencia_rolesAutorizados_notForbidden(String role) throws Exception {
        when(reporteTendenciaQuery.ejecutar(any(LocalDate.class), any(LocalDate.class), any()))
                .thenReturn(java.util.List.of());
        mockMvc.perform(get("/api/v1/reportes/tendencia")
                        .param("desde", DESDE).param("hasta", HASTA)
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── Unauthenticated → 401 ────────────────────────────────────────────────

    @ParameterizedTest(name = "Unauthenticated — {0} → 401")
    @ValueSource(strings = {"/api/v1/reportes/zona", "/api/v1/reportes/tendencia"})
    void reportes_sinAutenticacion_returns401(String path) throws Exception {
        mockMvc.perform(get(path).param("desde", DESDE).param("hasta", HASTA))
                .andExpect(status().isUnauthorized());
    }
}
