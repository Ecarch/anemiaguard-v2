package com.anemiaguard.auth.application.port.output;

import com.anemiaguard.auth.domain.model.User;

import java.util.Optional;
import java.util.Set;

public interface UserRepositoryPort {

    User save(User user, String passwordHash, Long actorId);

    Optional<User> findById(Long id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    User updateProfile(User user, Long actorId);

    void updatePasswordHash(Long userId, String newPasswordHash, Long actorId);

    Optional<String> findPasswordHashById(Long userId);

    Set<String> findPermissionsByUserId(Long userId);
}
