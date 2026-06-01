package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.PasswordResetTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PasswordResetTokenJpaRepository
        extends JpaRepository<PasswordResetTokenJpaEntity, Long> {

    Optional<PasswordResetTokenJpaEntity> findByTokenHashAndDeletedAtIsNull(String tokenHash);

    @Modifying
    @Query("UPDATE PasswordResetTokenJpaEntity t SET t.deletedAt = CURRENT_TIMESTAMP " +
           "WHERE t.userId = :userId AND t.usedAt IS NULL AND t.deletedAt IS NULL")
    void softDeleteByUserId(@Param("userId") Long userId);
}
