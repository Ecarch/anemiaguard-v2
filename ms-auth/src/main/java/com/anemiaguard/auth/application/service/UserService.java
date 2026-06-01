package com.anemiaguard.auth.application.service;

import com.anemiaguard.auth.application.port.input.ManageUserUseCase;
import com.anemiaguard.auth.application.port.output.*;
import com.anemiaguard.auth.domain.model.OAuthAccount;
import com.anemiaguard.auth.domain.model.OAuthProvider;
import com.anemiaguard.auth.domain.model.User;
import com.anemiaguard.auth.domain.model.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService implements ManageUserUseCase {

    private static final String ERR_NOT_FOUND        = "error.user.not_found";
    private static final String ERR_WRONG_PASSWORD   = "error.auth.wrong_current_password";
    private static final String ERR_ROLE_NOT_FOUND   = "error.role.not_found";
    private static final String ERR_CANNOT_UNLINK    = "error.oauth.cannot_unlink_only_account";

    private final UserRepositoryPort userRepository;
    private final OAuthAccountRepositoryPort oauthRepository;
    private final RoleRepositoryPort roleRepository;
    private final RefreshTokenRepositoryPort refreshTokenRepository;
    private final AuditPort audit;
    private final PasswordEncoder passwordEncoder;

    @Override
    public User findById(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_NOT_FOUND));
    }

    @Override
    @Transactional
    public User updateProfile(Long id, String name, String avatarUrl, Long actorId) {
        User user = findById(id);
        User updated = new User(user.id(), user.email(), user.username(),
                                name, avatarUrl,
                                user.status(), user.emailVerified(), user.mfaEnabled(),
                                user.roles(), user.createdAt());
        User saved = userRepository.updateProfile(updated, actorId);
        audit.log("USER_PROFILE_UPDATED", "User", id, actorId, null, null);
        return saved;
    }

    @Override
    @Transactional
    public void changePassword(Long id, String currentPassword, String newPassword, Long actorId) {
        String storedHash = userRepository.findPasswordHashById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "error.auth.no_password_set"));

        if (!passwordEncoder.matches(currentPassword, storedHash)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, ERR_WRONG_PASSWORD);
        }

        String newHash = passwordEncoder.encode(newPassword);
        userRepository.updatePasswordHash(id, newHash, actorId);
        refreshTokenRepository.revokeAllByUserId(id, "LOGOUT_ALL");
        audit.log("PASSWORD_CHANGED", "User", id, actorId, null, null);
    }

    @Override
    @Transactional
    public void assignRole(Long userId, String roleName, Long actorId) {
        findById(userId); // valida que existe
        Long roleId = roleRepository.findRoleIdByName(roleName)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_ROLE_NOT_FOUND));

        roleRepository.assignRoleToUser(userId, roleId, actorId);
        audit.log("ROLE_ASSIGNED", "User", userId, actorId, null, null,
                  null, roleName);
    }

    @Override
    @Transactional
    public void revokeRole(Long userId, String roleName, Long actorId) {
        findById(userId);
        Long roleId = roleRepository.findRoleIdByName(roleName)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, ERR_ROLE_NOT_FOUND));

        roleRepository.revokeRoleFromUser(userId, roleId);
        audit.log("ROLE_REVOKED", "User", userId, actorId, null, null,
                  roleName, null);
    }

    @Override
    public List<OAuthAccount> linkedAccounts(Long userId) {
        findById(userId);
        return oauthRepository.findByUserId(userId);
    }

    @Override
    @Transactional
    public void unlinkOAuthAccount(Long userId, OAuthProvider provider, Long actorId) {
        findById(userId);

        // Verificar que el usuario tendrá al menos una forma de autenticarse
        List<OAuthAccount> accounts = oauthRepository.findByUserId(userId);
        boolean hasPassword = userRepository.findPasswordHashById(userId).isPresent();
        boolean isLastOAuth = accounts.stream()
            .filter(a -> a.provider() == provider)
            .findFirst().isPresent() && accounts.size() == 1;

        if (isLastOAuth && !hasPassword) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, ERR_CANNOT_UNLINK);
        }

        oauthRepository.delete(userId, provider, actorId);
        audit.log("OAUTH_UNLINKED", "OAuthAccount", userId, actorId, null, null,
                  provider.name(), null);
    }

    @Override
    @Transactional
    public void suspendUser(Long userId, Long actorId) {
        User user = findById(userId);
        userRepository.updateProfile(user.withStatus(UserStatus.SUSPENDED), actorId);
        audit.log("USER_SUSPENDED", "User", userId, actorId, null, null,
                  UserStatus.ACTIVE.name(), UserStatus.SUSPENDED.name());
    }

    @Override
    @Transactional
    public void activateUser(Long userId, Long actorId) {
        User user = findById(userId);
        userRepository.updateProfile(user.withStatus(UserStatus.ACTIVE), actorId);
        audit.log("USER_ACTIVATED", "User", userId, actorId, null, null,
                  user.status().name(), UserStatus.ACTIVE.name());
    }
}
