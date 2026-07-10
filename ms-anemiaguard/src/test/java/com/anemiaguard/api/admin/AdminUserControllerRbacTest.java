package com.anemiaguard.api.admin;

import com.anemiaguard.application.user.UserCrudUseCase;
import com.anemiaguard.infrastructure.persistence.TokenBlacklistRepository;
import com.anemiaguard.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminUserController.class)
@TestPropertySource(properties = "jwt.secret=test-only-secret-for-rbac-tests-ok")
class AdminUserControllerRbacTest {

    @Autowired MockMvc mockMvc;

    @MockBean JwtTokenProvider jwtTokenProvider;
    @MockBean TokenBlacklistRepository tokenBlacklistRepository;
    @MockBean UserCrudUseCase userCrudUseCase;

    private static final String BASE = "/api/v1/admin/users";
    private static final String BODY = "{}";

    private static ResultMatcher notForbidden() {
        return result -> assertThat(result.getResponse().getStatus())
                .as("Expected NOT 403").isNotEqualTo(403);
    }

    // ─── GET /admin/users ─────────────────────────────────────────────────────

    @ParameterizedTest(name = "GET /admin/users — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void getUsers_rolesNoAdmin_returns403(String role) throws Exception {
        mockMvc.perform(get(BASE)
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getUsers_admin_notForbidden() throws Exception {
        when(userCrudUseCase.findAll(any())).thenReturn(Page.empty());
        mockMvc.perform(get(BASE)).andExpect(notForbidden());
    }

    // ─── GET /admin/users/{id} ────────────────────────────────────────────────

    @ParameterizedTest(name = "GET /admin/users/{id} — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void getUserById_rolesNoAdmin_returns403(String role) throws Exception {
        mockMvc.perform(get(BASE + "/" + UUID.randomUUID())
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void getUserById_admin_notForbidden() throws Exception {
        mockMvc.perform(get(BASE + "/" + UUID.randomUUID())).andExpect(notForbidden());
    }

    // ─── POST /admin/users ────────────────────────────────────────────────────

    @ParameterizedTest(name = "POST /admin/users — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void createUser_rolesNoAdmin_returns403(String role) throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON).content(BODY)
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void createUser_admin_notForbidden() throws Exception {
        mockMvc.perform(post(BASE).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(notForbidden());
    }

    // ─── PUT /admin/users/{id} ────────────────────────────────────────────────

    @ParameterizedTest(name = "PUT /admin/users/{id} — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void updateUser_rolesNoAdmin_returns403(String role) throws Exception {
        mockMvc.perform(put(BASE + "/" + UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(BODY)
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void updateUser_admin_notForbidden() throws Exception {
        mockMvc.perform(put(BASE + "/" + UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(notForbidden());
    }

    // ─── DELETE /admin/users/{id} ─────────────────────────────────────────────

    @ParameterizedTest(name = "DELETE /admin/users/{id} — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void deleteUser_rolesNoAdmin_returns403(String role) throws Exception {
        mockMvc.perform(delete(BASE + "/" + UUID.randomUUID())
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void deleteUser_admin_notForbidden() throws Exception {
        mockMvc.perform(delete(BASE + "/" + UUID.randomUUID())).andExpect(notForbidden());
    }

    // ─── POST /admin/users/{id}/roles ─────────────────────────────────────────

    @ParameterizedTest(name = "POST /admin/users/{id}/roles — {0} → 403")
    @ValueSource(strings = {"SUPERVISOR", "MEDICO", "PROMOTOR", "READONLY"})
    void assignRoles_rolesNoAdmin_returns403(String role) throws Exception {
        mockMvc.perform(post(BASE + "/" + UUID.randomUUID() + "/roles")
                        .contentType(MediaType.APPLICATION_JSON).content("[\"PROMOTOR\"]")
                        .with(org.springframework.security.test.web.servlet.request
                                .SecurityMockMvcRequestPostProcessors.user("u").roles(role)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void assignRoles_admin_notForbidden() throws Exception {
        mockMvc.perform(post(BASE + "/" + UUID.randomUUID() + "/roles")
                .contentType(MediaType.APPLICATION_JSON).content("[\"PROMOTOR\"]"))
                .andExpect(notForbidden());
    }
}
