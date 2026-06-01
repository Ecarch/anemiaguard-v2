package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.EmailVerificationJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EmailVerificationJpaRepository
        extends JpaRepository<EmailVerificationJpaEntity, Long> {

    Optional<EmailVerificationJpaEntity> findFirstByUserIdAndVerifiedAtIsNullAndDeletedAtIsNullOrderByCreatedAtDesc(Long userId);

    @Modifying
    @Query("UPDATE EmailVerificationJpaEntity e SET e.deletedAt = CURRENT_TIMESTAMP " +
           "WHERE e.userId = :userId AND e.verifiedAt IS NULL AND e.deletedAt IS NULL")
    void softDeleteByUserId(@Param("userId") Long userId);
}
