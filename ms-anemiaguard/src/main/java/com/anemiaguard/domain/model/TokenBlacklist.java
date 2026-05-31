package com.anemiaguard.domain.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "token_blacklist", schema = "auth")
@Getter @Builder
@NoArgsConstructor @AllArgsConstructor
public class TokenBlacklist {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "token_jti", unique = true, nullable = false, length = 36)
    private String tokenJti;

    @Column(name = "user_id", columnDefinition = "uuid")
    private UUID userId;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    @Column(name = "revoked_at", updatable = false)
    private OffsetDateTime revokedAt;

    @PrePersist
    void onCreate() {
        revokedAt = OffsetDateTime.now();
    }
}
