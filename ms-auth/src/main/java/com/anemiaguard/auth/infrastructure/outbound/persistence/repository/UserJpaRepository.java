package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

public interface UserJpaRepository extends JpaRepository<UserJpaEntity, Long> {

    Optional<UserJpaEntity> findByIdAndDeletedAtIsNull(Long id);

    Optional<UserJpaEntity> findByEmailAndDeletedAtIsNull(String email);

    boolean existsByEmailAndDeletedAtIsNull(String email);

    Optional<UserJpaEntity> findByUsernameAndDeletedAtIsNull(String username);

    boolean existsByUsernameAndDeletedAtIsNull(String username);

    @Query(value = """
        SELECT p.name FROM auth_schema.permissions p
        INNER JOIN auth_schema.role_permissions rp ON p.id = rp.permission_id
        INNER JOIN auth_schema.user_roles ur ON rp.role_id = ur.role_id
        WHERE ur.user_id = :userId
        """, nativeQuery = true)
    Set<String> findPermissionNamesByUserId(@Param("userId") Long userId);
}
