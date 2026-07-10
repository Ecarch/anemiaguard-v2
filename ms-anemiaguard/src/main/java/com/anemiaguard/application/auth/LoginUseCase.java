package com.anemiaguard.application.auth;

import com.anemiaguard.api.auth.dto.LoginRequest;
import com.anemiaguard.api.auth.dto.RefreshTokenRequest;
import com.anemiaguard.api.auth.dto.AuthResponse;
import com.anemiaguard.domain.model.TokenBlacklist;
import com.anemiaguard.domain.model.User;
import com.anemiaguard.infrastructure.persistence.TokenBlacklistRepository;
import com.anemiaguard.infrastructure.persistence.UserRepository;
import com.anemiaguard.security.JwtTokenProvider;
import com.anemiaguard.shared.exception.UnauthorizedException;
import com.auth0.jwt.interfaces.DecodedJWT;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LoginUseCase {

    private final UserRepository userRepository;
    private final TokenBlacklistRepository tokenBlacklistRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().strip().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));

        if (!user.isActive()) {
            throw new UnauthorizedException("Account is disabled");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid credentials");
        }

        return issueTokenPair(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        DecodedJWT decoded = jwtTokenProvider.verify(request.refreshToken())
                .orElseThrow(() -> new UnauthorizedException("Invalid or expired refresh token"));

        if (tokenBlacklistRepository.existsByTokenJti(decoded.getId())) {
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (!"refresh".equals(decoded.getClaim("type").asString())) {
            throw new UnauthorizedException("Not a refresh token");
        }

        // Blacklist used refresh token to prevent replay
        tokenBlacklistRepository.save(TokenBlacklist.builder()
                .tokenJti(decoded.getId())
                .userId(UUID.fromString(decoded.getSubject()))
                .expiresAt(toOffsetDateTime(decoded.getExpiresAtAsInstant()))
                .build());

        UUID userId = UUID.fromString(decoded.getSubject());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));

        return issueTokenPair(user);
    }

    @Transactional
    public void logout(String accessToken) {
        jwtTokenProvider.verify(accessToken).ifPresent(jwt ->
                tokenBlacklistRepository.save(TokenBlacklist.builder()
                        .tokenJti(jwt.getId())
                        .userId(UUID.fromString(jwt.getSubject()))
                        .expiresAt(toOffsetDateTime(jwt.getExpiresAtAsInstant()))
                        .build())
        );
    }

    private AuthResponse issueTokenPair(User user) {
        List<String> roles = user.getRoles().stream().map(r -> r.getName()).toList();
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), roles);
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());
        return new AuthResponse(accessToken, refreshToken, "Bearer", 28800L, roles);
    }

    private OffsetDateTime toOffsetDateTime(Instant instant) {
        return instant != null ? instant.atOffset(ZoneOffset.UTC) : null;
    }
}
