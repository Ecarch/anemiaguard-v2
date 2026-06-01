package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.RoleRepositoryPort;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserRoleId;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserRoleJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.UserRoleJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class RoleRepositoryAdapter implements RoleRepositoryPort {

    private final UserRoleJpaRepository userRoleJpaRepository;

    @Override
    public Optional<Long> findRoleIdByName(String roleName) {
        return Optional.ofNullable(userRoleJpaRepository.findRoleIdByName(roleName));
    }

    @Override
    public void assignRoleToUser(Long userId, Long roleId, Long grantedBy) {
        UserRoleId id = new UserRoleId(userId, roleId);
        if (userRoleJpaRepository.existsById(id)) {
            return;
        }
        try {
            UserRoleJpaEntity entity = new UserRoleJpaEntity();
            entity.setId(id);
            entity.setGrantedBy(grantedBy);
            entity.setGrantedAt(OffsetDateTime.now());
            userRoleJpaRepository.save(entity);
        } catch (DataIntegrityViolationException ignored) {
            // Concurrent insert hit the unique constraint — role already assigned
        }
    }

    @Override
    public void revokeRoleFromUser(Long userId, Long roleId) {
        userRoleJpaRepository.deleteByUserIdAndRoleId(userId, roleId);
    }

    @Override
    public Set<String> findRoleNamesByUserId(Long userId) {
        return userRoleJpaRepository.findRoleNamesByUserId(userId);
    }

    @Override
    public boolean userHasRole(Long userId, String roleName) {
        return userRoleJpaRepository.existsByUserIdAndRoleName(userId, roleName);
    }
}
