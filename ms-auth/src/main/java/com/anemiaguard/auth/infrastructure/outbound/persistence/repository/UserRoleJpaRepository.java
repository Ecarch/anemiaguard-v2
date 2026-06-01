package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserRoleId;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.UserRoleJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Set;

@Repository
public interface UserRoleJpaRepository extends JpaRepository<UserRoleJpaEntity, UserRoleId> {

    @Query(value = """
        SELECT r.name FROM auth_schema.roles r
        INNER JOIN auth_schema.user_roles ur ON ur.role_id = r.id
        WHERE ur.user_id = :userId AND r.deleted_at IS NULL
        """, nativeQuery = true)
    Set<String> findRoleNamesByUserId(@Param("userId") Long userId);

    @Query(value = "SELECT id FROM auth_schema.roles WHERE name = :name AND deleted_at IS NULL",
           nativeQuery = true)
    Long findRoleIdByName(@Param("name") String name);

    @Query(value = """
        SELECT COUNT(*) > 0 FROM auth_schema.user_roles ur
        INNER JOIN auth_schema.roles r ON r.id = ur.role_id
        WHERE ur.user_id = :userId AND r.name = :roleName AND r.deleted_at IS NULL
        """, nativeQuery = true)
    boolean existsByUserIdAndRoleName(@Param("userId") Long userId,
                                      @Param("roleName") String roleName);

    @Modifying
    @Query(value = "DELETE FROM auth_schema.user_roles WHERE user_id = :userId AND role_id = :roleId",
           nativeQuery = true)
    void deleteByUserIdAndRoleId(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
