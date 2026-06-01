package com.anemiaguard.auth.infrastructure.outbound.persistence.adapter;

import com.anemiaguard.auth.application.port.output.OAuthAccountRepositoryPort;
import com.anemiaguard.auth.domain.model.OAuthAccount;
import com.anemiaguard.auth.domain.model.OAuthProvider;
import com.anemiaguard.auth.infrastructure.outbound.persistence.entity.OAuthAccountJpaEntity;
import com.anemiaguard.auth.infrastructure.outbound.persistence.repository.OAuthAccountJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class OAuthAccountRepositoryAdapter implements OAuthAccountRepositoryPort {

    private final OAuthAccountJpaRepository jpaRepository;

    @Override
    public OAuthAccount save(OAuthAccount account, Long actorId) {
        OAuthAccountJpaEntity entity = new OAuthAccountJpaEntity();
        entity.setUserId(account.userId());
        entity.setProvider(account.provider().name());
        entity.setProviderSub(account.providerSub());
        entity.setProviderEmail(account.providerEmail());
        entity.setProviderName(account.providerName());
        entity.setCreatedAt(OffsetDateTime.now());
        entity.setCreatedBy(actorId != null ? actorId : 0L);
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<OAuthAccount> findByProviderAndSub(OAuthProvider provider, String providerSub) {
        return jpaRepository.findByProviderAndProviderSubAndDeletedAtIsNull(
                provider.name(), providerSub).map(this::toDomain);
    }

    @Override
    public Optional<OAuthAccount> findByUserIdAndProvider(Long userId, OAuthProvider provider) {
        return jpaRepository.findByUserIdAndProviderAndDeletedAtIsNull(
                userId, provider.name()).map(this::toDomain);
    }

    @Override
    public List<OAuthAccount> findByUserId(Long userId) {
        return jpaRepository.findByUserIdAndDeletedAtIsNull(userId)
            .stream().map(this::toDomain).toList();
    }

    @Override
    public void delete(Long userId, OAuthProvider provider, Long actorId) {
        jpaRepository.findByUserIdAndProviderAndDeletedAtIsNull(userId, provider.name())
            .ifPresent(entity -> {
                entity.setDeletedAt(OffsetDateTime.now());
                entity.setDeletedBy(actorId);
                jpaRepository.save(entity);
            });
    }

    private OAuthAccount toDomain(OAuthAccountJpaEntity e) {
        return new OAuthAccount(e.getId(), e.getUserId(),
                                OAuthProvider.from(e.getProvider()),
                                e.getProviderSub(), e.getProviderEmail(),
                                e.getProviderName(), e.getCreatedAt());
    }
}
