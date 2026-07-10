package com.anemiaguard.patient.api.referral;

import com.anemiaguard.patient.application.referral.AtenderDerivacionUseCase;
import com.anemiaguard.patient.application.referral.ConsultarDerivacionesUseCase;
import com.anemiaguard.patient.application.referral.CrearDerivacionManualUseCase;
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

@WebMvcTest(DerivacionController.class)
@ActiveProfiles("test")
@TestPropertySource(properties = "jwt.secret=test-only-secret-for-rbac-tests-ok")
class DerivacionControllerRbacTest {

    @Autowired MockMvc mockMvc;

    @MockBean ConsultarDerivacionesUseCase consultar;
    @MockBean AtenderDerivacionUseCase atender;
    @MockBean CrearDerivacionManualUseCase crear;

    private static final String BASE = "/api/v1/derivaciones";
    private static final UUID ID = UUID.randomUUID();

    private static ResultMatcher notForbidden() {
        return result -> assertThat(result.getResponse().getStatus())
                .as("Expected NOT 403").isNotEqualTo(403);
    }

    // ─── POST /derivaciones — ADMIN|MEDICO|SUPERVISOR; PROMOTOR+READONLY → 403

    @ParameterizedTest(name = "POST /derivaciones — {0} → 403")
    @ValueSource(strings = {"PROMOTOR", "READONLY"})
    void crear_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "POST /derivaciones — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "MEDICO", "SUPERVISOR"})
    void crear_rolesAutorizados_notForbidden(String role) throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /derivaciones — ADMIN|SUPERVISOR|MEDICO; PROMOTOR+READONLY → 403 ─

    @ParameterizedTest(name = "GET /derivaciones — {0} → 403")
    @ValueSource(strings = {"PROMOTOR", "READONLY"})
    void listar_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(get(BASE).with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /derivaciones — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO"})
    void listar_rolesAutorizados_notForbidden(String role) throws Exception {
        when(consultar.listar(any(), any())).thenReturn(Page.empty());
        mockMvc.perform(get(BASE).with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── GET /derivaciones/nino/{id} — ADMIN|SUPERVISOR|MEDICO|PROMOTOR; READONLY → 403

    @ParameterizedTest(name = "GET /derivaciones/nino/{id} — {0} → 403")
    @ValueSource(strings = {"READONLY"})
    void porNino_readonly_returns403(String role) throws Exception {
        mockMvc.perform(get(BASE + "/nino/" + ID).with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "GET /derivaciones/nino/{id} — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "SUPERVISOR", "MEDICO", "PROMOTOR"})
    void porNino_rolesAutorizados_notForbidden(String role) throws Exception {
        when(consultar.porNino(any())).thenReturn(List.of());
        mockMvc.perform(get(BASE + "/nino/" + ID).with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }

    // ─── PUT /derivaciones/{id}/atender — ADMIN|MEDICO; SUPERVISOR+PROMOTOR+READONLY → 403

    @ParameterizedTest(name = "PUT /derivaciones/{id}/atender — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "PROMOTOR", "READONLY"})
    void atender_rolesNoAutorizados_returns403(String role) throws Exception {
        mockMvc.perform(put(BASE + "/" + ID + "/atender")
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "PUT /derivaciones/{id}/atender — {0} → no 403")
    @ValueSource(strings = {"ADMIN", "MEDICO"})
    void atender_rolesAutorizados_notForbidden(String role) throws Exception {
        mockMvc.perform(put(BASE + "/" + ID + "/atender")
                        .contentType(MediaType.APPLICATION_JSON).content("{}")
                        .with(user("test-id").roles(role)))
                .andExpect(notForbidden());
    }
}
