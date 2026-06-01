package com.anemiaguard.auth.application.port.output;

import java.util.Optional;
import java.util.Set;

public interface RoleRepositoryPort {

    Optional<Long> findRoleIdByName(String roleName);

    void assignRoleToUser(Long userId, Long roleId, Long grantedBy);

    void revokeRoleFromUser(Long userId, Long roleId);

    Set<String> findRoleNamesByUserId(Long userId);

    boolean userHasRole(Long userId, String roleName);
}
