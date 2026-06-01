package com.anemiaguard.auth.infrastructure.outbound.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users", schema = "auth_schema")
@Getter @Setter @NoArgsConstructor
public class UserJpaEntity extends BaseEntity {

    @Column(unique = true, length = 255)
    private String email;

    @Column(unique = true, length = 50)
    private String username;

    @Column(length = 255)
    private String name;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "email_verified", nullable = false)
    private boolean emailVerified;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "mfa_enabled", nullable = false)
    private boolean mfaEnabled;

    @Column(name = "mfa_secret_hash", length = 500)
    private String mfaSecretHash;
}
