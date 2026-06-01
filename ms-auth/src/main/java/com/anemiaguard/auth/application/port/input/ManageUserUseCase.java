package com.anemiaguard.auth.application.port.input;

import com.anemiaguard.auth.domain.model.OAuthAccount;
import com.anemiaguard.auth.domain.model.OAuthProvider;
import com.anemiaguard.auth.domain.model.User;

import java.util.List;

public interface ManageUserUseCase {

    User findById(Long id);

    User updateProfile(Long id, String name, String avatarUrl, Long actorId);

    void changePassword(Long id, String currentPassword, String newPassword, Long actorId);

    void assignRole(Long userId, String roleName, Long actorId);

    void revokeRole(Long userId, String roleName, Long actorId);

    List<OAuthAccount> linkedAccounts(Long userId);

    void unlinkOAuthAccount(Long userId, OAuthProvider provider, Long actorId);

    void suspendUser(Long userId, Long actorId);

    void activateUser(Long userId, Long actorId);
}
