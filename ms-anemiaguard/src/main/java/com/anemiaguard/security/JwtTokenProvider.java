package com.anemiaguard.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Component
public class JwtTokenProvider {

    private final Algorithm algorithm;
    private final JWTVerifier verifier;
    private final long accessTokenHours;
    private final long refreshTokenDays;

    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.access-token-hours:8}") long accessTokenHours,
            @Value("${jwt.refresh-token-days:7}") long refreshTokenDays) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.verifier = JWT.require(algorithm).build();
        this.accessTokenHours = accessTokenHours;
        this.refreshTokenDays = refreshTokenDays;
    }

    public String generateAccessToken(UUID userId, List<String> roles) {
        return JWT.create()
                .withSubject(userId.toString())
                .withClaim("roles", roles)
                .withJWTId(UUID.randomUUID().toString())
                .withIssuedAt(Instant.now())
                .withExpiresAt(Instant.now().plus(accessTokenHours, ChronoUnit.HOURS))
                .sign(algorithm);
    }

    public String generateRefreshToken(UUID userId) {
        return JWT.create()
                .withSubject(userId.toString())
                .withClaim("type", "refresh")
                .withJWTId(UUID.randomUUID().toString())
                .withIssuedAt(Instant.now())
                .withExpiresAt(Instant.now().plus(refreshTokenDays, ChronoUnit.DAYS))
                .sign(algorithm);
    }

    public Optional<DecodedJWT> verify(String token) {
        try {
            return Optional.of(verifier.verify(token));
        } catch (JWTVerificationException e) {
            log.debug("JWT verification failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    public Optional<String> extractJti(String token) {
        return verify(token).map(DecodedJWT::getId);
    }

    public Optional<UUID> extractUserId(String token) {
        return verify(token).map(jwt -> UUID.fromString(jwt.getSubject()));
    }
}
