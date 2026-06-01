package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.RefreshTokenJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, Long> {

    Optional<RefreshTokenJpaEntity> findByTokenHashAndDeletedAtIsNull(String tokenHash);

    @Modifying
    @Query("""
        UPDATE RefreshTokenJpaEntity t
        SET t.revokedAt = :now, t.revokeReason = :reason, t.updatedAt = :now
        WHERE t.userId = :userId AND t.revokedAt IS NULL AND t.deletedAt IS NULL
        """)
    void revokeAllActiveByUserId(@Param("userId") Long userId,
                                  @Param("reason") String reason,
                                  @Param("now") OffsetDateTime now);

    @Modifying
    @Query("DELETE FROM RefreshTokenJpaEntity t WHERE t.expiresAt < :now")
    void deleteExpiredBefore(@Param("now") OffsetDateTime now);
}
