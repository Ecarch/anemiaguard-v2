package com.example.auth.application.port.output;

import com.example.auth.domain.model.OAuthAccount;
import com.example.auth.domain.model.OAuthProvider;

import java.util.List;
import java.util.Optional;

public interface OAuthAccountRepositoryPort {

    OAuthAccount save(OAuthAccount account, Long actorId);

    Optional<OAuthAccount> findByProviderAndSub(OAuthProvider provider, String providerSub);

    Optional<OAuthAccount> findByUserIdAndProvider(Long userId, OAuthProvider provider);

    List<OAuthAccount> findByUserId(Long userId);

    void delete(Long userId, OAuthProvider provider, Long actorId);
}
