package com.anemiaguard.auth.infrastructure.outbound.jwt;

import com.anemiaguard.auth.application.port.output.JwtPayload;
import com.anemiaguard.auth.application.port.output.TokenPort;
import com.anemiaguard.auth.domain.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
public class JwtAdapter implements TokenPort {

    private final SecretKey signingKey;
    private final long accessTokenExpirationMs;
    private final SecureRandom secureRandom = new SecureRandom();

    public JwtAdapter(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-token-expiration-ms}") long accessTokenExpirationMs) {
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpirationMs = accessTokenExpirationMs;
    }

    @Override
    public String generateAccessToken(User user, Set<String> permissions) {
        Date now    = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpirationMs);

        return Jwts.builder()
            .subject(String.valueOf(user.id()))
            .claim("email",  user.email())
            .claim("roles",  user.roles())
            .claim("status", user.status().name())
            .claim("perms",  permissions)
            .issuedAt(now)
            .expiration(expiry)
            .signWith(signingKey)
            .compact();
    }

    @Override
    public Optional<JwtPayload> extractPayload(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

            Long userId = Long.parseLong(claims.getSubject());

            List<String> rolesList = claims.get("roles", List.class);
            Set<String> roles = rolesList != null ? new HashSet<>(rolesList) : Set.of();

            List<String> permsList = claims.get("perms", List.class);
            Set<String> perms = permsList != null ? new HashSet<>(permsList) : Set.of();

            String status = claims.get("status", String.class);

            return Optional.of(new JwtPayload(userId, roles, perms, status));
        } catch (JwtException | IllegalArgumentException | ClassCastException e) {
            log.debug("Invalid JWT token: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<Long> extractUserId(String token) {
        return extractPayload(token).map(JwtPayload::userId);
    }

    @Override
    public boolean isAccessTokenValid(String token) {
        return extractPayload(token).isPresent();
    }

    @Override
    public String generateRefreshToken() {
        return UUID.randomUUID().toString() + UUID.randomUUID();
    }

    @Override
    public String generateVerificationCode() {
        return String.format("%06d", secureRandom.nextInt(1_000_000));
    }

    @Override
    public String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
