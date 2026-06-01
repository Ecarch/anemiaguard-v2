package com.anemiaguard.auth.infrastructure.outbound.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

// Maps to the composite-PK join table — no surrogate id in the schema
@Entity
@Table(name = "user_roles", schema = "auth_schema")
@Getter @Setter @NoArgsConstructor
public class UserRoleJpaEntity {

    @EmbeddedId
    private UserRoleId id;

    @Column(name = "granted_by")
    private Long grantedBy;

    @Column(name = "granted_at", nullable = false)
    private OffsetDateTime grantedAt;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;
}
