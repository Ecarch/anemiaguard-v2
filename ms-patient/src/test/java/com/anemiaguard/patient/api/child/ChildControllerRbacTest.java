package com.anemiaguard.patient.api.child;

import com.anemiaguard.patient.application.child.ActualizarNinoUseCase;
import com.anemiaguard.patient.application.child.BuscarNinosUseCase;
import com.anemiaguard.patient.application.child.ConsultarHistorialUseCase;
import com.anemiaguard.patient.application.child.EmpadronarNinoUseCase;
import com.anemiaguard.patient.application.child.ObtenerContextoIaUseCase;
import com.anemiaguard.patient.application.child.ObtenerNinoUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChildController.class)
@ActiveProfiles("test")
@TestPropertySource(properties = "jwt.secret=test-only-secret-for-rbac-tests-ok")
class ChildControllerRbacTest {

    @Autowired MockMvc mockMvc;

    @MockBean EmpadronarNinoUseCase empadronar;
    @MockBean BuscarNinosUseCase buscar;
    @MockBean ObtenerNinoUseCase obtener;
    @MockBean ActualizarNinoUseCase actualizar;
    @MockBean ConsultarHistorialUseCase historial;
    @MockBean ObtenerContextoIaUseCase contextoIa;

    private static final String BASE = "/api/v1/ninos";
    private static final UUID ID = UUID.randomUUID();

    private static ResultMatcher notForbidden() {
        return result -> assertThat(result.getResponse().getStatus())
                .as("Expected NOT 403").isNotEqualTo(403);
    }

    // ─── POST /ninos — hasRole('PROMOTOR') or hasRole('ADMIN') ───────────────

    @ParameterizedTest(name = "POST /ninos — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "READONLY"})
    void empadronar_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    void empadronar_promotor_notForbidden() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles("PROMOTOR")))
                .andExpect(notForbidden());
    }

    @Test
    void empadronar_admin_notForbidden() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles("ADMIN")))
                .andExpect(notForbidden());
    }

    // ─── GET /ninos — todos los roles ─────────────────────────────────────────

    @ParameterizedTest(name = "GET /ninos — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void buscar_todosLosRoles_notForbidden(String role) throws Exception {
        when(buscar.execute(any(), any(), any(), any())).thenReturn(Page.empty());
        mockMvc.perform(get(BASE).with(user("u").roles(role)))
                .andExpect(notForbidden());
    }

    @Test
    void buscar_sinAutenticacion_returns401() throws Exception {
        mockMvc.perform(get(BASE)).andExpect(status().isUnauthorized());
    }

    // ─── GET /ninos/{id} — PROMOTOR|SUPERVISOR|MEDICO|ADMIN; READONLY → 403 ──

    @Test
    void obtener_readonly_returns403() throws Exception {
        mockMvc.perform(get(BASE + "/" + ID).with(user("u").roles("READONLY")))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /ninos/{id} — {0} → no 403")
    @ValueSource(strings = {"PROMOTOR", "SUPERVISOR", "MEDICO", "ADMIN"})
    void obtener_rolesAutorizados_notForbidden(String role) throws Exception {
        mockMvc.perform(get(BASE + "/" + ID).with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── PUT /ninos/{id} — PROMOTOR|SUPERVISOR|ADMIN; MEDICO+READONLY → 403 ──

    @ParameterizedTest(name = "PUT /ninos/{id} — {0} → 403")
    @ValueSource(strings = {"MEDICO", "READONLY"})
    void actualizar_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(put(BASE + "/" + ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "PUT /ninos/{id} — {0} → no 403")
    @ValueSource(strings = {"PROMOTOR", "SUPERVISOR", "ADMIN"})
    void actualizar_rolesAutorizados_notForbidden(String role) throws Exception {
        mockMvc.perform(put(BASE + "/" + ID)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /ninos/{id}/historial — igual que GET /{id} ─────────────────────

    @Test
    void historial_readonly_returns403() throws Exception {
        mockMvc.perform(get(BASE + "/" + ID + "/historial").with(user("u").roles("READONLY")))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /{id}/historial — {0} → no 403")
    @ValueSource(strings = {"PROMOTOR", "SUPERVISOR", "MEDICO", "ADMIN"})
    void historial_rolesAutorizados_notForbidden(String role) throws Exception {
        when(historial.execute(any())).thenReturn(List.of());
        mockMvc.perform(get(BASE + "/" + ID + "/historial").with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /ninos/{id}/contexto-ia — MEDICO|SUPERVISOR|ADMIN; PROMOTOR+READONLY → 403

    @ParameterizedTest(name = "GET /{id}/contexto-ia — {0} → 403")
    @ValueSource(strings = {"PROMOTOR", "READONLY"})
    void contextoIa_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(get(BASE + "/" + ID + "/contexto-ia").with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /{id}/contexto-ia — {0} → no 403")
    @ValueSource(strings = {"MEDICO", "SUPERVISOR", "ADMIN"})
    void contextoIa_rolesAutorizados_notForbidden(String role) throws Exception {
        mockMvc.perform(get(BASE + "/" + ID + "/contexto-ia").with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }
}
