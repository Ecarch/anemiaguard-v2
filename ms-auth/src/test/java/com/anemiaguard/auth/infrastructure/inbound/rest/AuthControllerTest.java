package com.anemiaguard.auth.infrastructure.inbound.rest;

import com.anemiaguard.auth.application.port.input.ManageAuthUseCase;
import com.anemiaguard.auth.domain.model.AuthTokenPair;
import com.anemiaguard.auth.domain.model.User;
import com.anemiaguard.auth.domain.model.UserStatus;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.LoginRequest;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.RegisterRequest;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.RefreshTokenRequest;
import com.anemiaguard.auth.infrastructure.inbound.rest.dto.VerifyEmailRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = AuthController.class,
    excludeAutoConfiguration = {
        SecurityAutoConfiguration.class,
        SecurityFilterAutoConfiguration.class,
        org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration.class,
        org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration.class
    }
)
class AuthControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean ManageAuthUseCase authUseCase;
    @MockBean com.anemiaguard.auth.application.port.output.ApiErrorRepositoryPort apiErrorRepository;
    @MockBean com.anemiaguard.auth.application.port.output.TokenPort tokenPort;

    private static final User PENDING_USER = new User(
            1L, "test@example.com", "carlos_dev", "carlos_dev", null,
            UserStatus.PENDING_VERIFICATION, false, false,
            Set.of("ROLE_USER"), OffsetDateTime.now());

    private static final AuthTokenPair TOKEN_PAIR =
            AuthTokenPair.of("access-token", "refresh-token", 900L);

    @Test
    void register_withValidPayload_returns201WithUserBody() throws Exception {
        when(authUseCase.register(any())).thenReturn(PENDING_USER);

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new RegisterRequest("test@example.com", "carlos_dev", "Password123!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.username").value("carlos_dev"))
                .andExpect(jsonPath("$.status").value("PENDING_VERIFICATION"));
    }

    @Test
    void register_withInvalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new RegisterRequest("not-an-email", "carlos_dev", "Password123!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"));
    }

    @Test
    void register_withInvalidUsername_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new RegisterRequest("test@example.com", "ab", "Password123!"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"));
    }

    @Test
    void register_withShortPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new RegisterRequest("test@example.com", "carlos_dev", "short"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("validation_failed"));
    }

    @Test
    void login_withValidCredentials_returns200WithTokens() throws Exception {
        when(authUseCase.login(eq("test@example.com"), eq("password123"), any(), any()))
                .thenReturn(TOKEN_PAIR);

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new LoginRequest("test@example.com", "password123"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void login_withMissingPassword_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@example.com\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refresh_withValidToken_returns200WithNewTokens() throws Exception {
        when(authUseCase.refresh(eq("valid-refresh-token"), any())).thenReturn(TOKEN_PAIR);

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new RefreshTokenRequest("valid-refresh-token"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-token"));
    }

    @Test
    void forgotPassword_withValidEmail_returns202() throws Exception {
        mockMvc.perform(post("/api/v1/auth/forgot-password")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@example.com\"}"))
                .andExpect(status().isAccepted());
    }

    @Test
    void verifyEmail_withValidCodeAndEmail_returns204() throws Exception {
        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new VerifyEmailRequest("test@example.com", "123456"))))
                .andExpect(status().isNoContent());
    }

    @Test
    void verifyEmail_withNonNumericCode_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"test@example.com\",\"code\":\"abc123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void verifyEmail_withInvalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/v1/auth/verify-email")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"not-an-email\",\"code\":\"123456\"}"))
                .andExpect(status().isBadRequest());
    }
}
