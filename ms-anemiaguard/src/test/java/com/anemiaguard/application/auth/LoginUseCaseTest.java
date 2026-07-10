package com.anemiaguard.application.auth;

import com.anemiaguard.api.auth.dto.LoginRequest;
import com.anemiaguard.api.auth.dto.AuthResponse;
import com.anemiaguard.domain.model.Role;
import com.anemiaguard.domain.model.User;
import com.anemiaguard.infrastructure.persistence.TokenBlacklistRepository;
import com.anemiaguard.infrastructure.persistence.UserRepository;
import com.anemiaguard.security.JwtTokenProvider;
import com.anemiaguard.shared.exception.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginUseCaseTest {

    @Mock UserRepository userRepository;
    @Mock TokenBlacklistRepository tokenBlacklistRepository;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks LoginUseCase loginUseCase;

    private User activeUser;

    @BeforeEach
    void setUp() {
        Role promotor = new Role(3, "PROMOTOR", "Promotor Comunitario");
        activeUser = User.builder()
                .id(UUID.randomUUID())
                .email("test@example.com")
                .passwordHash("$2a$12$hashed")
                .isActive(true)
                .roles(Set.of(promotor))
                .build();
    }

    @Test
    void login_withValidCredentials_returnsAuthResponse() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("password", "$2a$12$hashed")).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any(), any())).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = loginUseCase.login(new LoginRequest("test@example.com", "password"));

        assertThat(response.accessToken()).isEqualTo("access-token");
        assertThat(response.refreshToken()).isEqualTo("refresh-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.roles()).containsExactly("PROMOTOR");
    }

    @Test
    void login_withWrongPassword_throwsUnauthorized() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches(any(), any())).thenReturn(false);

        assertThatThrownBy(() -> loginUseCase.login(new LoginRequest("test@example.com", "wrong")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void login_withInactiveUser_throwsUnauthorized() {
        activeUser.setActive(false);
        when(userRepository.findByEmail(any())).thenReturn(Optional.of(activeUser));

        assertThatThrownBy(() -> loginUseCase.login(new LoginRequest("test@example.com", "password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Account is disabled");
    }

    @Test
    void login_withUnknownEmail_throwsUnauthorized() {
        when(userRepository.findByEmail(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> loginUseCase.login(new LoginRequest("unknown@example.com", "password")))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    void login_withUppercaseEmail_normalizesAndSucceeds() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("password", "$2a$12$hashed")).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any(), any())).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = loginUseCase.login(new LoginRequest("TEST@EXAMPLE.COM", "password"));

        assertThat(response.accessToken()).isEqualTo("access-token");
    }

    @Test
    void login_withTrailingWhitespaceEmail_normalizesAndSucceeds() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(activeUser));
        when(passwordEncoder.matches("password", "$2a$12$hashed")).thenReturn(true);
        when(jwtTokenProvider.generateAccessToken(any(), any())).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(any())).thenReturn("refresh-token");

        AuthResponse response = loginUseCase.login(new LoginRequest("  test@example.com  ", "password"));

        assertThat(response.accessToken()).isEqualTo("access-token");
    }

    @Test
    void logout_withValidToken_blacklistsJti() {
        com.auth0.jwt.interfaces.DecodedJWT decoded = mock(com.auth0.jwt.interfaces.DecodedJWT.class);
        when(decoded.getId()).thenReturn(UUID.randomUUID().toString());
        when(decoded.getSubject()).thenReturn(UUID.randomUUID().toString());
        when(decoded.getExpiresAtAsInstant()).thenReturn(java.time.Instant.now().plusSeconds(3600));
        when(jwtTokenProvider.verify("valid-token")).thenReturn(Optional.of(decoded));

        loginUseCase.logout("valid-token");

        verify(tokenBlacklistRepository).save(any());
    }
}
