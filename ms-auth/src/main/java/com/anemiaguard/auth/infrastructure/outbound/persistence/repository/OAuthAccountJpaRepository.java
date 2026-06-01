package com.anemiaguard.auth.infrastructure.outbound.persistence.repository;

import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.OAuthAccountJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OAuthAccountJpaRepository extends JpaRepository<OAuthAccountJpaEntity, Long> {

    Optional<OAuthAccountJpaEntity> findByProviderAndProviderSubAndDeletedAtIsNull(
            String provider, String providerSub);

    Optional<OAuthAccountJpaEntity> findByUserIdAndProviderAndDeletedAtIsNull(
            Long userId, String provider);

    List<OAuthAccountJpaEntity> findByUserIdAndDeletedAtIsNull(Long userId);
}
