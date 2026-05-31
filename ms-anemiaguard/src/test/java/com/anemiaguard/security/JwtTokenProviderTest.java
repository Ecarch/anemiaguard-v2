package com.anemiaguard.security;

import com.auth0.jwt.interfaces.DecodedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;
    private static final UUID USER_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider(
                "test-secret-at-least-256-bits-for-hmac-sha256-test-only-do-not-use-in-prod",
                8L, 7L);
    }

    @Test
    void generateAccessToken_containsUserIdAndRoles() {
        String token = provider.generateAccessToken(USER_ID, List.of("ADMIN"));

        Optional<DecodedJWT> decoded = provider.verify(token);
        assertThat(decoded).isPresent();
        assertThat(decoded.get().getSubject()).isEqualTo(USER_ID.toString());
        assertThat(decoded.get().getClaim("roles").asList(String.class)).contains("ADMIN");
        assertThat(decoded.get().getId()).isNotBlank();
    }

    @Test
    void generateRefreshToken_hasTypeRefresh() {
        String token = provider.generateRefreshToken(USER_ID);

        Optional<DecodedJWT> decoded = provider.verify(token);
        assertThat(decoded).isPresent();
        assertThat(decoded.get().getClaim("type").asString()).isEqualTo("refresh");
    }

    @Test
    void verify_withInvalidToken_returnsEmpty() {
        Optional<DecodedJWT> result = provider.verify("not.a.valid.token");
        assertThat(result).isEmpty();
    }

    @Test
    void extractJti_returnsUuidFormat() {
        String token = provider.generateAccessToken(USER_ID, List.of("PROMOTOR"));
        Optional<String> jti = provider.extractJti(token);
        assertThat(jti).isPresent();
        assertThat(jti.get()).matches("[0-9a-f-]{36}");
    }

    @Test
    void twoAccessTokens_haveDifferentJti() {
        String token1 = provider.generateAccessToken(USER_ID, List.of("PROMOTOR"));
        String token2 = provider.generateAccessToken(USER_ID, List.of("PROMOTOR"));
        assertThat(provider.extractJti(token1)).isNotEqualTo(provider.extractJti(token2));
    }
}
