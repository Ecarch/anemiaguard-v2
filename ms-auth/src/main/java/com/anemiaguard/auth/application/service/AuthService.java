package com.anemiaguard.auth.application.service;

import com.anemiaguard.auth.application.port.input.CompleteProfileCommand;
import com.anemiaguard.auth.application.port.input.ManageAuthUseCase;
import com.anemiaguard.auth.application.port.input.UserRegistrationCommand;
import com.anemiaguard.auth.application.port.output.*;
import com.anemiaguard.auth.domain.model.LoginSession;
import com.anemiaguard.auth.domain.model.*;
import com.anemiaguard.person.application.port.output.PersonRepositoryPort;
import com.anemiaguard.person.domain.model.Person;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService implements ManageAuthUseCase {

    private static final String ERR_INVALID_CREDENTIALS  = "error.auth.invalid_credentials";
    private static final String ERR_EMAIL_EXISTS         = "error.auth.email_already_exists";
    private static final String ERR_USERNAME_EXISTS      = "error.auth.username_already_exists";
    private static final String ERR_ACCOUNT_SUSPENDED    = "error.auth.account_suspended";
    private static final String ERR_INVALID_TOKEN        = "error.auth.invalid_token";
    private static final String ERR_TOKEN_EXPIRED        = "error.auth.token_expired";
    private static final String ERR_PROFILE_COMPLETE     = "error.auth.profile_already_complete";

    private final UserRepositoryPort                userRepository;
    private final OAuthAccountRepositoryPort        oauthRepository;
    private final RefreshTokenRepositoryPort        refreshTokenRepository;
    private final PasswordResetTokenRepositoryPort  passwordResetTokenRepository;
    private final EmailVerificationRepositoryPort   emailVerificationRepository;
    private final RoleRepositoryPort                roleRepository;
    private final PersonRepositoryPort              personRepository;
    private final LoginSessionRepositoryPort        loginSessionRepository;
    private final AuditPort                         audit;
    private final EmailPort                         email;
    private final TokenPort                         tokenPort;
    private final PasswordEncoder                   passwordEncoder;

    @Value("${app.jwt.refresh-token-expiration-ms}")
    private long refreshExpirationMs;

    @Value("${app.jwt.access-token-expiration-ms}")
    private long accessExpirationMs;

    @Value("${app.token.password-reset-expiration-minutes:60}")
    private long passwordResetExpirationMinutes;

    @Value("${app.token.email-verification-expiration-minutes:5}")
    private long emailVerificationExpirationMinutes;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
    @Transactional
    public User register(UserRegistrationCommand command) {
        String normalizedEmail = command.email().toLowerCase().strip();
        String username = command.username().strip();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ERR_EMAIL_EXISTS);
        }
        if (userRepository.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ERR_USERNAME_EXISTS);
        }

        String hash = passwordEncoder.encode(command.password());
        User user = new User(null, normalizedEmail, username, username,
                null, UserStatus.PENDING_VERIFICATION, false, false, Set.of("ROLE_USER"), null);

        User saved = userRepository.save(user, hash, 0L);

        roleRepository.findRoleIdByName("ROLE_USER")
                .ifPresent(roleId -> roleRepository.assignRoleToUser(saved.id(), roleId, 0L));

        issueEmailVerificationToken(saved);
        audit.log("USER_REGISTERED", "User", saved.id(), null, saved.email(), null);
        return saved;
    }

    @Override
    @Transactional
    public void completeProfile(Long userId, CompleteProfileCommand command) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "error.user.not_found"));

        if (user.status() != UserStatus.PENDING_PROFILE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ERR_PROFILE_COMPLETE);
        }

        if (personRepository.findByUserId(userId).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ERR_PROFILE_COMPLETE);
        }

        Person person = new Person(null, userId,
                null, null,
                command.firstName(), command.paternalSurname(), command.maternalSurname(),
                command.dateOfBirth(), null, command.phone(),
                command.countryCode(), command.ubigeo(), null);
        personRepository.save(person);

        User activated = new User(user.id(), user.email(), user.username(),
                command.firstName(), user.avatarUrl(),
                UserStatus.ACTIVE, user.emailVerified(), user.mfaEnabled(), user.roles(), user.createdAt());
        userRepository.updateProfile(activated, userId);

        audit.log("PROFILE_COMPLETED", "User", userId, userId, user.email(), null);
    }

    @Override
    @Transactional
    public AuthTokenPair login(String emailInput, String password, String ipAddress,
                               String deviceInfo) {
        String normalizedEmail = emailInput.toLowerCase().strip();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_CREDENTIALS));

        if (!user.canLogin()) {
            if (user.status() == UserStatus.SUSPENDED) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, ERR_ACCOUNT_SUSPENDED);
            }
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "error.auth.account_not_active");
        }

        String storedHash = userRepository.findPasswordHashById(user.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_CREDENTIALS));

        if (!passwordEncoder.matches(password, storedHash)) {
            audit.log("LOGIN_FAILED", "User", user.id(), null, normalizedEmail, ipAddress);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ERR_INVALID_CREDENTIALS);
        }

        AuthTokenPair tokens = issueTokenPair(user, ipAddress, deviceInfo);
        loginSessionRepository.save(new LoginSession(null, user.id(), user.email(),
                ipAddress, deviceInfo, OffsetDateTime.now()));
        audit.log("LOGIN_SUCCESS", "User", user.id(), user.id(), user.email(), ipAddress);
        return tokens;
    }

    @Override
    @Transactional
    public AuthTokenPair loginWithOAuth(OAuthProvider provider, String providerSub,
                                        String providerEmail, String providerName,
                                        String ipAddress, String deviceInfo) {
        User user = oauthRepository.findByProviderAndSub(provider, providerSub)
                .map(account -> userRepository.findById(account.userId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "error.user.not_found")))
                .orElseGet(() -> findOrCreateUserByEmail(providerEmail, providerName, provider,
                        providerSub));

        if (user.status() == UserStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ERR_ACCOUNT_SUSPENDED);
        }

        boolean[] newLinkCreated = {false};
        oauthRepository.findByProviderAndSub(provider, providerSub).orElseGet(() -> {
            newLinkCreated[0] = true;
            OAuthAccount account = new OAuthAccount(null, user.id(), provider, providerSub,
                    providerEmail, providerName, null);
            return oauthRepository.save(account, user.id());
        });

        if (newLinkCreated[0] && user.email() != null) {
            email.sendOAuthAccountLinked(user.email(), user.name(), provider.name());
        }

        AuthTokenPair tokens = issueTokenPair(user, ipAddress, deviceInfo);
        loginSessionRepository.save(new LoginSession(null, user.id(), user.email(),
                ipAddress, deviceInfo, OffsetDateTime.now()));
        audit.log("OAUTH_LOGIN_SUCCESS", "User", user.id(), user.id(), user.email(), ipAddress);
        return tokens;
    }

    @Override
    @Transactional
    public AuthTokenPair refresh(String rawRefreshToken, String ipAddress) {
        String hash = tokenPort.hashToken(rawRefreshToken);

        RefreshToken token = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_TOKEN));

        if (!token.isValid()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ERR_TOKEN_EXPIRED);
        }

        User user = userRepository.findById(token.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_TOKEN));

        refreshTokenRepository.save(token.markUsed());
        return issueTokenPair(user, ipAddress, token.deviceInfo());
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken) {
        String hash = tokenPort.hashToken(rawRefreshToken);
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            refreshTokenRepository.save(token.revoke("LOGOUT"));
            audit.log("LOGOUT", "RefreshToken", token.id(), token.userId(), null, null);
        });
    }

    @Override
    @Transactional
    public void logoutAll(Long userId) {
        refreshTokenRepository.revokeAllByUserId(userId, "LOGOUT_ALL");
        audit.log("LOGOUT_ALL", "User", userId, userId, null, null);
    }

    @Override
    @Transactional
    public void forgotPassword(String emailInput) {
        String normalizedEmail = emailInput.toLowerCase().strip();
        // Generic response — do not reveal whether the email exists (OWASP)
        userRepository.findByEmail(normalizedEmail).ifPresent(user -> {
            String rawToken = UUID.randomUUID().toString();
            String tokenHash = tokenPort.hashToken(rawToken);

            passwordResetTokenRepository.deleteByUserId(user.id());

            PasswordResetToken resetToken = new PasswordResetToken(null, user.id(), tokenHash,
                    OffsetDateTime.now().plusMinutes(passwordResetExpirationMinutes), null, null);
            passwordResetTokenRepository.save(resetToken);

            String link = frontendUrl + "/reset-password?token=" + rawToken;
            email.sendPasswordReset(user.email(), user.name(), link);
            audit.log("PASSWORD_RESET_REQUESTED", "User", user.id(), null, user.email(), null);
        });
    }

    @Override
    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        String tokenHash = tokenPort.hashToken(rawToken);

        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_TOKEN));

        if (!token.isValid()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ERR_TOKEN_EXPIRED);
        }

        String newHash = passwordEncoder.encode(newPassword);
        userRepository.updatePasswordHash(token.userId(), newHash, token.userId());
        passwordResetTokenRepository.save(token.markUsed());

        // Proves email ownership — auto-verify and activate if still pending
        userRepository.findById(token.userId()).ifPresent(user -> {
            if (!user.emailVerified()) {
                userRepository.updateProfile(user.withEmailVerified(), token.userId());
            }
        });

        audit.log("PASSWORD_RESET_COMPLETED", "User", token.userId(), token.userId(), null, null);
    }

    @Override
    @Transactional
    public void verifyEmail(String emailInput, String code) {
        String normalizedEmail = emailInput.toLowerCase().strip();

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_TOKEN));

        if (user.status() == UserStatus.SUSPENDED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ERR_ACCOUNT_SUSPENDED);
        }

        EmailVerification verification = emailVerificationRepository.findPendingByUserId(user.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        ERR_INVALID_TOKEN));

        if (!verification.isValid()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ERR_TOKEN_EXPIRED);
        }

        String codeHash = tokenPort.hashToken(code);
        if (!verification.codeMatches(codeHash)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ERR_INVALID_TOKEN);
        }

        userRepository.updateProfile(user.withEmailVerified(), user.id());
        emailVerificationRepository.save(verification.markVerified());

        audit.log("EMAIL_VERIFIED", "User", user.id(), user.id(), user.email(), null);
    }

    // ─── Helpers privados ────────────────────────────────────────────────────

    private AuthTokenPair issueTokenPair(User user, String ipAddress, String deviceInfo) {
        Set<String> permissions = userRepository.findPermissionsByUserId(user.id());
        String accessToken = tokenPort.generateAccessToken(user, permissions);
        String rawRefresh  = tokenPort.generateRefreshToken();
        String refreshHash = tokenPort.hashToken(rawRefresh);

        RefreshToken token = new RefreshToken(null, user.id(), refreshHash, deviceInfo, ipAddress,
                OffsetDateTime.now().plusNanos(refreshExpirationMs * 1_000_000L),
                null, null, null, null);
        refreshTokenRepository.save(token);

        return AuthTokenPair.of(accessToken, rawRefresh, accessExpirationMs / 1000);
    }

    private void issueEmailVerificationToken(User user) {
        String rawCode  = tokenPort.generateVerificationCode();
        String codeHash = tokenPort.hashToken(rawCode);

        emailVerificationRepository.deleteByUserId(user.id());

        EmailVerification verification = new EmailVerification(null, user.id(), user.email(),
                codeHash,
                OffsetDateTime.now().plusMinutes(emailVerificationExpirationMinutes),
                null, null);
        emailVerificationRepository.save(verification);

        email.sendEmailVerification(user.email(), user.name(), rawCode);
    }

    private User findOrCreateUserByEmail(String providerEmail, String providerName,
                                          OAuthProvider provider, String providerSub) {
        if (providerEmail != null) {
            var existing = userRepository.findByEmail(providerEmail.toLowerCase());
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        User newUser = new User(null,
                providerEmail != null ? providerEmail.toLowerCase() : null,
                null,  // username — not set for OAuth accounts
                providerName, null,
                UserStatus.ACTIVE, providerEmail != null, false, Set.of("ROLE_USER"), null);

        User saved = userRepository.save(newUser, null, 0L);
        roleRepository.findRoleIdByName("ROLE_USER")
                .ifPresent(roleId -> roleRepository.assignRoleToUser(saved.id(), roleId, 0L));

        // Partial person — only display name available from OAuth provider
        Person partialPerson = new Person(null, saved.id(),
                null, null,
                providerName, null, null,
                null, null, null, null, null, null);
        personRepository.save(partialPerson);

        audit.log("USER_REGISTERED_OAUTH", "User", saved.id(), null, saved.email(), null);
        return saved;
    }
}
