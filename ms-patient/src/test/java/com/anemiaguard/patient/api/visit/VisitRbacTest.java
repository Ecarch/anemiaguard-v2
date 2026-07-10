package com.anemiaguard.patient.api.visit;

import com.anemiaguard.patient.application.child.ConsultarHistorialUseCase;
import com.anemiaguard.patient.application.image.EncolarAnalisisIaUseCase;
import com.anemiaguard.patient.application.image.SubirImagenUseCase;
import com.anemiaguard.patient.application.visit.CompletarVisitaUseCase;
import com.anemiaguard.patient.application.visit.ConsultarResultadoIaUseCase;
import com.anemiaguard.patient.application.visit.RegistrarVisitaUseCase;
import com.anemiaguard.patient.application.visit.SincronizarBatchUseCase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({VisitController.class, BatchSyncController.class,
        com.anemiaguard.patient.api.image.ImageController.class})
@ActiveProfiles("test")
@TestPropertySource(properties = "jwt.secret=test-only-secret-for-rbac-tests-ok")
class VisitRbacTest {

    @Autowired MockMvc mockMvc;

    @MockBean RegistrarVisitaUseCase registrar;
    @MockBean CompletarVisitaUseCase completar;
    @MockBean ConsultarHistorialUseCase consultarHistorial;
    @MockBean ConsultarResultadoIaUseCase resultadoIa;
    @MockBean SincronizarBatchUseCase sincronizar;
    @MockBean SubirImagenUseCase subirImagen;
    @MockBean EncolarAnalisisIaUseCase encolar;

    private static final String VISITAS = "/api/v1/visitas";
    private static final UUID ID = UUID.randomUUID();

    private static ResultMatcher notForbidden() {
        return result -> assertThat(result.getResponse().getStatus())
                .as("Expected NOT 403").isNotEqualTo(403);
    }

    // ─── POST /visitas — hasRole('PROMOTOR') only ─────────────────────────────

    @ParameterizedTest(name = "POST /visitas — {0} → 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO", "READONLY"})
    void registrarVisita_rolesNoPromotor_returns403(String role) throws Exception {
        mockMvc.perform(post(VISITAS)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "POST /visitas — PROMOTOR → no 403")
    @ValueSource(strings = {"PROMOTOR"})
    void registrarVisita_promotor_notForbidden(String role) throws Exception {
        mockMvc.perform(post(VISITAS)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── PUT /visitas/{id}/completar — hasRole('PROMOTOR') only ──────────────

    @ParameterizedTest(name = "PUT /visitas/{id}/completar — {0} → 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO", "READONLY"})
    void completarVisita_rolesNoPromotor_returns403(String role) throws Exception {
        mockMvc.perform(put(VISITAS + "/" + ID + "/completar")
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "PUT /visitas/{id}/completar — PROMOTOR → no 403")
    @ValueSource(strings = {"PROMOTOR"})
    void completarVisita_promotor_notForbidden(String role) throws Exception {
        mockMvc.perform(put(VISITAS + "/" + ID + "/completar")
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /visitas/nino/{id} — PROMOTOR|MEDICO|SUPERVISOR|ADMIN; READONLY → 403

    @ParameterizedTest(name = "GET /visitas/nino/{id} — {0} → 403")
    @ValueSource(strings = {"READONLY"})
    void visitasPorNino_readonly_returns403(String role) throws Exception {
        mockMvc.perform(get(VISITAS + "/nino/" + ID).with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /visitas/nino/{id} — {0} → no 403")
    @ValueSource(strings = {"PROMOTOR", "MEDICO", "SUPERVISOR", "ADMIN"})
    void visitasPorNino_rolesAutorizados_notForbidden(String role) throws Exception {
        when(consultarHistorial.execute(any())).thenReturn(List.of());
        mockMvc.perform(get(VISITAS + "/nino/" + ID).with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /visitas/{id}/resultado — PROMOTOR|MEDICO|SUPERVISOR|ADMIN; READONLY → 403

    @ParameterizedTest(name = "GET /visitas/{id}/resultado — {0} → 403")
    @ValueSource(strings = {"READONLY"})
    void resultado_readonly_returns403(String role) throws Exception {
        mockMvc.perform(get(VISITAS + "/" + ID + "/resultado").with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /visitas/{id}/resultado — {0} → no 403")
    @ValueSource(strings = {"PROMOTOR", "MEDICO", "SUPERVISOR", "ADMIN"})
    void resultado_rolesAutorizados_notForbidden(String role) throws Exception {
        mockMvc.perform(get(VISITAS + "/" + ID + "/resultado").with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── POST /visitas/sync — hasRole('PROMOTOR') only ────────────────────────

    @ParameterizedTest(name = "POST /visitas/sync — {0} → 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO", "READONLY"})
    void syncBatch_rolesNoPromotor_returns403(String role) throws Exception {
        mockMvc.perform(post(VISITAS + "/sync")
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "POST /visitas/sync — PROMOTOR → no 403")
    @ValueSource(strings = {"PROMOTOR"})
    void syncBatch_promotor_notForbidden(String role) throws Exception {
        mockMvc.perform(post(VISITAS + "/sync")
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── POST /visitas/{id}/imagen — hasRole('PROMOTOR') only ─────────────────

    @ParameterizedTest(name = "POST /visitas/{id}/imagen — {0} → 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO", "READONLY"})
    void subirImagen_rolesNoPromotor_returns403(String role) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "x.jpg", "image/jpeg", new byte[]{1});
        mockMvc.perform(multipart(VISITAS + "/" + ID + "/imagen")
                        .file(file)
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "POST /visitas/{id}/imagen — PROMOTOR → no 403")
    @ValueSource(strings = {"PROMOTOR"})
    void subirImagen_promotor_notForbidden(String role) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "x.jpg", "image/jpeg", new byte[]{1});
        mockMvc.perform(multipart(VISITAS + "/" + ID + "/imagen")
                        .file(file)
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }
}
