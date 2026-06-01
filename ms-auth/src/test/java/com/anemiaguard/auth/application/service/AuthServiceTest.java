package com.anemiaguard.auth.application.service;

import com.anemiaguard.auth.application.port.input.CompleteProfileCommand;
import com.anemiaguard.auth.application.port.input.UserRegistrationCommand;
import com.anemiaguard.auth.application.port.output.*;
import com.anemiaguard.auth.domain.model.LoginSession;
import com.anemiaguard.auth.domain.model.*;
import com.anemiaguard.person.application.port.output.PersonRepositoryPort;
import com.anemiaguard.person.domain.model.Person;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepositoryPort               userRepository;
    @Mock OAuthAccountRepositoryPort       oauthRepository;
    @Mock RefreshTokenRepositoryPort       refreshTokenRepository;
    @Mock PasswordResetTokenRepositoryPort passwordResetTokenRepository;
    @Mock EmailVerificationRepositoryPort  emailVerificationRepository;
    @Mock RoleRepositoryPort               roleRepository;
    @Mock PersonRepositoryPort             personRepository;
    @Mock LoginSessionRepositoryPort       loginSessionRepository;
    @Mock AuditPort                        audit;
    @Mock EmailPort                        email;
    @Mock TokenPort                        tokenPort;
    @Mock PasswordEncoder                  passwordEncoder;

    @InjectMocks AuthService authService;

    private static final User ACTIVE_USER = new User(
            1L, "user@example.com", "testuser", "Test User", null,
            UserStatus.ACTIVE, true, false, Set.of("ROLE_USER"), OffsetDateTime.now());

    private static final User PENDING_USER = new User(
            1L, "user@example.com", "testuser", "testuser", null,
            UserStatus.PENDING_VERIFICATION, false, false, Set.of("ROLE_USER"), OffsetDateTime.now());

    private static final User PENDING_PROFILE_USER = new User(
            1L, "user@example.com", "testuser", "testuser", null,
            UserStatus.PENDING_PROFILE, true, false, Set.of("ROLE_USER"), OffsetDateTime.now());

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(authService, "refreshExpirationMs", 604800000L);
        ReflectionTestUtils.setField(authService, "accessExpirationMs", 900000L);
        ReflectionTestUtils.setField(authService, "passwordResetExpirationMinutes", 60L);
        ReflectionTestUtils.setField(authService, "emailVerificationExpirationMinutes", 5L);
        ReflectionTestUtils.setField(authService, "frontendUrl", "http://localhost:3000");
    }

    // ─── register ──────────────────────────────────────────────────────────────

    private static final UserRegistrationCommand REG_CMD =
            new UserRegistrationCommand("test@example.com", "carlos_dev", "password123");

    @Test
    void register_withNewEmailAndUsername_createsUserAndVerificationToken() {
        when(userRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("carlos_dev")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.save(any(), eq("hashed"), eq(0L))).thenReturn(PENDING_USER);
        when(roleRepository.findRoleIdByName("ROLE_USER")).thenReturn(Optional.of(1L));
        when(tokenPort.generateVerificationCode()).thenReturn("123456");
        when(tokenPort.hashToken("123456")).thenReturn("code-hash");
        when(emailVerificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User result = authService.register(REG_CMD);

        assertThat(result.email()).isEqualTo("user@example.com");
        verify(personRepository, never()).save(any());
        verify(emailVerificationRepository).save(argThat(v ->
                v.userId().equals(1L) && v.expiresAt().isAfter(OffsetDateTime.now())));
        verify(email).sendEmailVerification(eq("user@example.com"), eq("testuser"), eq("123456"));
        verify(audit).log(eq("USER_REGISTERED"), eq("User"), eq(1L), any(), any(), any());
    }

    @Test
    void register_withExistingEmail_throwsConflict() {
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        UserRegistrationCommand cmd = new UserRegistrationCommand(
                "existing@example.com", "ana_lopez", "pass12345");

        assertThatThrownBy(() -> authService.register(cmd))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(userRepository, never()).save(any(), any(), any());
        verify(personRepository, never()).save(any());
    }

    @Test
    void register_withExistingUsername_throwsConflict() {
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("taken_user")).thenReturn(true);

        UserRegistrationCommand cmd = new UserRegistrationCommand(
                "new@example.com", "taken_user", "pass12345");

        assertThatThrownBy(() -> authService.register(cmd))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(userRepository, never()).save(any(), any(), any());
    }

    // ─── completeProfile ───────────────────────────────────────────────────────

    private static final CompleteProfileCommand PROFILE_CMD = new CompleteProfileCommand(
            "Carlos", "Ramirez", "Torres",
            LocalDate.of(1995, 3, 20), "PE", null, "987654321");

    @Test
    void completeProfile_withNoPriorPerson_createsPersonAndActivatesUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(PENDING_PROFILE_USER));
        when(personRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(personRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.updateProfile(any(), eq(1L))).thenReturn(ACTIVE_USER);

        authService.completeProfile(1L, PROFILE_CMD);

        verify(personRepository).save(argThat(p ->
                p.userId().equals(1L)
                && "Carlos".equals(p.firstName())
                && "PE".equals(p.countryCode())));
        verify(userRepository).updateProfile(argThat(u ->
                u.status() == UserStatus.ACTIVE && "Carlos".equals(u.name())), eq(1L));
        verify(audit).log(eq("PROFILE_COMPLETED"), eq("User"), eq(1L), any(), any(), any());
    }

    @Test
    void completeProfile_withExistingPerson_throwsConflict() {
        Person existing = new Person(5L, 1L, null, null,
                "Carlos", null, null, null, null, null, null, null, OffsetDateTime.now());

        when(userRepository.findById(1L)).thenReturn(Optional.of(PENDING_PROFILE_USER));
        when(personRepository.findByUserId(1L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.completeProfile(1L, PROFILE_CMD))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(personRepository, never()).save(any());
        verify(userRepository, never()).updateProfile(any(), any());
    }

    @Test
    void completeProfile_withUnknownUser_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.completeProfile(99L, PROFILE_CMD))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    // ─── login ─────────────────────────────────────────────────────────────────

    @Test
    void login_withValidCredentials_returnsTokenPair() {
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(ACTIVE_USER));
        when(userRepository.findPasswordHashById(1L)).thenReturn(Optional.of("hashed"));
        when(userRepository.findPermissionsByUserId(1L)).thenReturn(Set.of("USER_READ"));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(tokenPort.generateAccessToken(eq(ACTIVE_USER), any())).thenReturn("access-token");
        when(tokenPort.generateRefreshToken()).thenReturn("raw-refresh");
        when(tokenPort.hashToken("raw-refresh")).thenReturn("hashed-refresh");

        AuthTokenPair result = authService.login("user@example.com", "password123", "127.0.0.1", null);

        assertThat(result.accessToken()).isEqualTo("access-token");
        assertThat(result.tokenType()).isEqualTo("Bearer");
        verify(loginSessionRepository).save(argThat(s ->
                s.userId().equals(1L) && "127.0.0.1".equals(s.ipAddress())));
    }

    @Test
    void login_withUnknownEmail_throwsUnauthorized() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login("unknown@example.com", "pass", "127.0.0.1", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void login_withWrongPassword_throwsUnauthorized() {
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(ACTIVE_USER));
        when(userRepository.findPasswordHashById(1L)).thenReturn(Optional.of("hashed"));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login("user@example.com", "wrong", "127.0.0.1", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(audit).log(eq("LOGIN_FAILED"), any(), any(), any(), any(), eq("127.0.0.1"));
    }

    @Test
    void login_withPendingVerificationAccount_throwsForbidden() {
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(PENDING_USER));

        assertThatThrownBy(() -> authService.login("user@example.com", "pass", "127.0.0.1", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));

        verify(userRepository, never()).findPasswordHashById(any());
    }

    @Test
    void login_withSuspendedAccount_throwsForbidden() {
        User suspended = new User(1L, "user@example.com", null, "Test", null,
                UserStatus.SUSPENDED, true, false, Set.of(), OffsetDateTime.now());
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(suspended));

        assertThatThrownBy(() -> authService.login("user@example.com", "pass", "127.0.0.1", null))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    // ─── refresh ───────────────────────────────────────────────────────────────

    @Test
    void refresh_withValidToken_rotatesAndReturnsNewPair() {
        RefreshToken token = new RefreshToken(10L, 1L, "hashed-refresh", null, "127.0.0.1",
                OffsetDateTime.now().plusDays(7), null, null, null, null);

        when(tokenPort.hashToken("raw-refresh")).thenReturn("hashed-refresh");
        when(refreshTokenRepository.findByTokenHash("hashed-refresh")).thenReturn(Optional.of(token));
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(userRepository.findPermissionsByUserId(1L)).thenReturn(Set.of("USER_READ"));
        when(tokenPort.generateAccessToken(eq(ACTIVE_USER), any())).thenReturn("new-access");
        when(tokenPort.generateRefreshToken()).thenReturn("new-raw-refresh");
        when(tokenPort.hashToken("new-raw-refresh")).thenReturn("new-hashed");

        AuthTokenPair result = authService.refresh("raw-refresh", "127.0.0.1");

        assertThat(result.accessToken()).isEqualTo("new-access");
        verify(refreshTokenRepository).save(argThat(t -> t.usedAt() != null));
    }

    @Test
    void refresh_withExpiredToken_throwsUnauthorized() {
        RefreshToken expired = new RefreshToken(10L, 1L, "hashed", null, null,
                OffsetDateTime.now().minusDays(1), null, null, null, null);

        when(tokenPort.hashToken("raw")).thenReturn("hashed");
        when(refreshTokenRepository.findByTokenHash("hashed")).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authService.refresh("raw", "127.0.0.1"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    // ─── logout ────────────────────────────────────────────────────────────────

    @Test
    void logout_withValidToken_revokesIt() {
        RefreshToken token = new RefreshToken(10L, 1L, "hashed", null, null,
                OffsetDateTime.now().plusDays(7), null, null, null, null);

        when(tokenPort.hashToken("raw")).thenReturn("hashed");
        when(refreshTokenRepository.findByTokenHash("hashed")).thenReturn(Optional.of(token));

        authService.logout("raw");

        verify(refreshTokenRepository).save(argThat(t -> t.revokedAt() != null));
    }

    @Test
    void logoutAll_revokesAllUserTokens() {
        authService.logoutAll(1L);

        verify(refreshTokenRepository).revokeAllByUserId(1L, "LOGOUT_ALL");
        verify(audit).log(eq("LOGOUT_ALL"), any(), eq(1L), any(), any(), any());
    }

    // ─── forgotPassword ────────────────────────────────────────────────────────

    @Test
    void forgotPassword_withKnownEmail_persistsTokenAndSendsEmail() {
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(ACTIVE_USER));
        when(tokenPort.hashToken(any())).thenReturn("reset-hash");
        when(passwordResetTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        authService.forgotPassword("user@example.com");

        verify(passwordResetTokenRepository).deleteByUserId(1L);
        verify(passwordResetTokenRepository).save(argThat(t ->
                t.userId().equals(1L) && t.expiresAt().isAfter(OffsetDateTime.now())));
        verify(email).sendPasswordReset(eq("user@example.com"), eq("Test User"),
                contains("reset-password"));
    }

    @Test
    void forgotPassword_withUnknownEmail_doesNothingVisibly() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        authService.forgotPassword("unknown@example.com");

        verifyNoInteractions(email, passwordResetTokenRepository);
    }

    // ─── resetPassword ─────────────────────────────────────────────────────────

    @Test
    void resetPassword_withValidToken_updatesPasswordAndMarkUsed() {
        PasswordResetToken token = new PasswordResetToken(5L, 1L, "reset-hash",
                OffsetDateTime.now().plusHours(1), null, OffsetDateTime.now());

        when(tokenPort.hashToken("raw-reset")).thenReturn("reset-hash");
        when(passwordResetTokenRepository.findByTokenHash("reset-hash"))
                .thenReturn(Optional.of(token));
        when(passwordEncoder.encode("newPassword1!")).thenReturn("new-hashed");
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));
        when(passwordResetTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        authService.resetPassword("raw-reset", "newPassword1!");

        verify(userRepository).updatePasswordHash(1L, "new-hashed", 1L);
        verify(passwordResetTokenRepository).save(argThat(t -> t.usedAt() != null));
        verify(audit).log(eq("PASSWORD_RESET_COMPLETED"), any(), eq(1L), any(), any(), any());
    }

    @Test
    void resetPassword_withExpiredToken_throwsUnauthorized() {
        PasswordResetToken expired = new PasswordResetToken(5L, 1L, "reset-hash",
                OffsetDateTime.now().minusMinutes(1), null, OffsetDateTime.now());

        when(tokenPort.hashToken("raw")).thenReturn("reset-hash");
        when(passwordResetTokenRepository.findByTokenHash("reset-hash"))
                .thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authService.resetPassword("raw", "newPassword1!"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));

        verify(userRepository, never()).updatePasswordHash(any(), any(), any());
    }

    @Test
    void resetPassword_withInvalidToken_throwsUnauthorized() {
        when(tokenPort.hashToken("bad")).thenReturn("bad-hash");
        when(passwordResetTokenRepository.findByTokenHash("bad-hash"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.resetPassword("bad", "newPassword1!"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    // ─── verifyEmail ───────────────────────────────────────────────────────────

    @Test
    void verifyEmail_withValidCode_setsPendingProfileAndMarkVerified() {
        EmailVerification verification = new EmailVerification(3L, 1L, "user@example.com",
                "code-hash", OffsetDateTime.now().plusMinutes(5), null, OffsetDateTime.now());

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(PENDING_USER));
        when(emailVerificationRepository.findPendingByUserId(1L)).thenReturn(Optional.of(verification));
        when(tokenPort.hashToken("123456")).thenReturn("code-hash");
        when(userRepository.updateProfile(any(), eq(1L))).thenReturn(PENDING_PROFILE_USER);
        when(emailVerificationRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        authService.verifyEmail("user@example.com", "123456");

        verify(userRepository).updateProfile(
                argThat(u -> u.emailVerified() && u.status() == UserStatus.PENDING_PROFILE),
                eq(1L));
        verify(emailVerificationRepository).save(argThat(v -> v.verifiedAt() != null));
        verify(audit).log(eq("EMAIL_VERIFIED"), any(), eq(1L), any(), any(), any());
    }

    @Test
    void verifyEmail_withExpiredCode_throwsUnauthorized() {
        EmailVerification expired = new EmailVerification(3L, 1L, "user@example.com",
                "code-hash", OffsetDateTime.now().minusMinutes(1), null, OffsetDateTime.now());

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(PENDING_USER));
        when(emailVerificationRepository.findPendingByUserId(1L)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> authService.verifyEmail("user@example.com", "123456"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void verifyEmail_withWrongCode_throwsUnauthorized() {
        EmailVerification verification = new EmailVerification(3L, 1L, "user@example.com",
                "correct-hash", OffsetDateTime.now().plusMinutes(5), null, OffsetDateTime.now());

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(PENDING_USER));
        when(emailVerificationRepository.findPendingByUserId(1L)).thenReturn(Optional.of(verification));
        when(tokenPort.hashToken("999999")).thenReturn("wrong-hash");

        assertThatThrownBy(() -> authService.verifyEmail("user@example.com", "999999"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void verifyEmail_withUnknownEmail_throwsUnauthorized() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.verifyEmail("unknown@example.com", "123456"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void completeProfile_withActiveUser_throwsConflict() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(ACTIVE_USER));

        assertThatThrownBy(() -> authService.completeProfile(1L, PROFILE_CMD))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.CONFLICT));

        verify(personRepository, never()).save(any());
        verify(userRepository, never()).updateProfile(any(), any());
    }

    @Test
    void verifyEmail_withSuspendedUser_throwsForbidden() {
        User suspended = new User(1L, "user@example.com", null, "Test", null,
                UserStatus.SUSPENDED, false, false, Set.of(), OffsetDateTime.now());
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(suspended));

        assertThatThrownBy(() -> authService.verifyEmail("user@example.com", "123456"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(ex -> assertThat(((ResponseStatusException) ex).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }
}
