package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.UserRepositoryPort;
import com.anemiaguard.auth.domain.model.User;
import com.anemiaguard.auth.domain.model.UserStatus;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.UserJpaRepository;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.UserRoleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class UserRepositoryAdapter implements UserRepositoryPort {

    private final UserJpaRepository jpaRepository;
    private final UserRoleJpaRepository userRoleJpaRepository;

    @Override
    public User save(User user, String passwordHash, Long actorId) {
        UserJpaEntity entity = new UserJpaEntity();
        entity.setEmail(user.email());
        entity.setUsername(user.username());
        entity.setName(user.name());
        entity.setAvatarUrl(user.avatarUrl());
        entity.setStatus(user.status().name());
        entity.setEmailVerified(user.emailVerified());
        entity.setMfaEnabled(user.mfaEnabled());
        entity.setPasswordHash(passwordHash);
        entity.setCreatedAt(OffsetDateTime.now());
        entity.setCreatedBy(actorId != null ? actorId : 0L);
        return toDomain(jpaRepository.save(entity), Set.of());
    }

    @Override
    public Optional<User> findById(Long id) {
        return jpaRepository.findByIdAndDeletedAtIsNull(id)
            .map(e -> toDomain(e, findRoles(e.getId())));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return jpaRepository.findByEmailAndDeletedAtIsNull(email)
            .map(e -> toDomain(e, findRoles(e.getId())));
    }

    @Override
    public boolean existsByEmail(String email) {
        return jpaRepository.existsByEmailAndDeletedAtIsNull(email);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return jpaRepository.findByUsernameAndDeletedAtIsNull(username)
            .map(e -> toDomain(e, findRoles(e.getId())));
    }

    @Override
    public boolean existsByUsername(String username) {
        return jpaRepository.existsByUsernameAndDeletedAtIsNull(username);
    }

    @Override
    public User updateProfile(User user, Long actorId) {
        UserJpaEntity entity = jpaRepository.findByIdAndDeletedAtIsNull(user.id())
            .orElseThrow(() -> new IllegalStateException("user not found: " + user.id()));
        entity.setName(user.name());
        entity.setAvatarUrl(user.avatarUrl());
        entity.setStatus(user.status().name());
        entity.setEmailVerified(user.emailVerified());
        entity.setUpdatedAt(OffsetDateTime.now());
        entity.setUpdatedBy(actorId);
        return toDomain(jpaRepository.save(entity), findRoles(user.id()));
    }

    @Override
    public void updatePasswordHash(Long userId, String newPasswordHash, Long actorId) {
        UserJpaEntity entity = jpaRepository.findByIdAndDeletedAtIsNull(userId)
            .orElseThrow(() -> new IllegalStateException("user not found: " + userId));
        entity.setPasswordHash(newPasswordHash);
        entity.setUpdatedAt(OffsetDateTime.now());
        entity.setUpdatedBy(actorId);
        jpaRepository.save(entity);
    }

    @Override
    public Optional<String> findPasswordHashById(Long userId) {
        return jpaRepository.findByIdAndDeletedAtIsNull(userId)
            .map(UserJpaEntity::getPasswordHash)
            .filter(hash -> hash != null && !hash.isBlank());
    }

    @Override
    public Set<String> findPermissionsByUserId(Long userId) {
        return jpaRepository.findPermissionNamesByUserId(userId);
    }

    private Set<String> findRoles(Long userId) {
        return userRoleJpaRepository.findRoleNamesByUserId(userId);
    }

    private User toDomain(UserJpaEntity e, Set<String> roles) {
        return new User(e.getId(), e.getEmail(), e.getUsername(),
                        e.getName(), e.getAvatarUrl(),
                        UserStatus.valueOf(e.getStatus()), e.isEmailVerified(),
                        e.isMfaEnabled(), roles, e.getCreatedAt());
    }
}
