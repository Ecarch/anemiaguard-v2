package com.anemiaguard.auth.application.service;

import com.anemiaguard.auth.application.port.output.*;
import com.anemiaguard.auth.domain.model.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepositoryPort userRepository;
    @Mock OAuthAccountRepositoryPort oauthRepository;
    @Mock RoleRepositoryPort roleRepository;
    @Mock RefreshTokenRepositoryPort refreshTokenRepository;
    @Mock AuditPort audit;
    @Mock PasswordEncoder passwordEncoder;

    @InjectMocks UserService userService;

    private static final User ACTIVE_USER = new User(
            1L, "user@example.com", "testuser", "Test User", null,
            UserStatus.ACTIVE, true, false, Set.of("ROLE_USER"), OffsetDateTime.now());

    @Test
    void findById_withExistingUser_returnsUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));

        User result = userService.findById(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.email()).isEqualTo("user@example.com");
    }

    @Test
    void findById_withMissingUser_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void updateProfile_updatesNameAndAvatarUrl() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        User updated = new User(1L, "user@example.com", "testuser", "New Name",
                "http://avatar.url", UserStatus.ACTIVE, true, false, Set.of("ROLE_USER"), OffsetDateTime.now());
        when(userRepository.updateProfile(any(), eq(1L))).thenReturn(updated);

        User result = userService.updateProfile(1L, "New Name", "http://avatar.url", 1L);

        assertThat(result.name()).isEqualTo("New Name");
        verify(audit).log(eq("USER_PROFILE_UPDATED"), any(), eq(1L), eq(1L), any(), any());
    }

    @Test
    void changePassword_withCorrectCurrentPassword_updatesHashAndRevokesTokens() {
        when(userRepository.findPasswordHashById(1L)).thenReturn(Optional.of("old-hash"));
        when(passwordEncoder.matches("old-pass", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-pass")).thenReturn("new-hash");

        userService.changePassword(1L, "old-pass", "new-pass", 1L);

        verify(userRepository).updatePasswordHash(1L, "new-hash", 1L);
        verify(refreshTokenRepository).revokeAllByUserId(1L, "LOGOUT_ALL");
        verify(audit).log(eq("PASSWORD_CHANGED"), any(), eq(1L), eq(1L), any(), any());
    }

    @Test
    void changePassword_withWrongCurrentPassword_throwsUnauthorized() {
        when(userRepository.findPasswordHashById(1L)).thenReturn(Optional.of("hash"));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        assertThatThrownBy(() -> userService.changePassword(1L, "wrong", "new-pass12", 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(userRepository, never()).updatePasswordHash(any(), any(), any());
    }

    @Test
    void unlinkOAuthAccount_withOnlyOAuthAndNoPassword_throwsConflict() {
        OAuthAccount googleAccount = new OAuthAccount(1L, 1L, OAuthProvider.GOOGLE,
                "google-sub", "user@gmail.com", "Test User", OffsetDateTime.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(oauthRepository.findByUserId(1L)).thenReturn(List.of(googleAccount));
        when(userRepository.findPasswordHashById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.unlinkOAuthAccount(1L, OAuthProvider.GOOGLE, 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(oauthRepository, never()).delete(any(), any(), any());
    }

    @Test
    void unlinkOAuthAccount_withPasswordSet_unlinksSuccessfully() {
        OAuthAccount googleAccount = new OAuthAccount(1L, 1L, OAuthProvider.GOOGLE,
                "google-sub", "user@gmail.com", "Test User", OffsetDateTime.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(oauthRepository.findByUserId(1L)).thenReturn(List.of(googleAccount));
        when(userRepository.findPasswordHashById(1L)).thenReturn(Optional.of("hash"));

        userService.unlinkOAuthAccount(1L, OAuthProvider.GOOGLE, 1L);

        verify(oauthRepository).delete(1L, OAuthProvider.GOOGLE, 1L);
    }

    @Test
    void suspendUser_setsStatusToSuspended() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(userRepository.updateProfile(any(), eq(1L))).thenReturn(ACTIVE_USER);

        userService.suspendUser(1L, 1L);

        verify(userRepository).updateProfile(argThat(u -> u.status() == UserStatus.SUSPENDED), eq(1L));
        verify(audit).log(eq("USER_SUSPENDED"), any(), eq(1L), eq(1L), any(), any(),
                eq("ACTIVE"), eq("SUSPENDED"));
    }

    @Test
    void assignRole_withExistingRole_assignsIt() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(roleRepository.findRoleIdByName("ROLE_ADMIN")).thenReturn(Optional.of(2L));

        userService.assignRole(1L, "ROLE_ADMIN", 1L);

        verify(roleRepository).assignRoleToUser(1L, 2L, 1L);
        verify(audit).log(eq("ROLE_ASSIGNED"), any(), eq(1L), eq(1L), any(), any(), any(), eq("ROLE_ADMIN"));
    }

    @Test
    void assignRole_withNonExistentRole_throwsNotFound() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(roleRepository.findRoleIdByName("ROLE_NONEXISTENT")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.assignRole(1L, "ROLE_NONEXISTENT", 1L))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }
}
