package com.anemiaguard.patient.domain.child;

import com.anemiaguard.patient.api.child.dto.GuardianDTO;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "guardians", schema = "clinical")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Guardian {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "child_id", nullable = false, columnDefinition = "uuid")
    private UUID childId;

    @Column(name = "full_name", nullable = false, length = 200)
    private String fullName;

    @Column(length = 50)
    private String relationship;

    @Column(length = 20)
    private String phone;

    @Column(name = "education_level", length = 50)
    private String educationLevel;

    // V005: nuevos campos
    @Column(length = 8)
    private String dni;

    @Column(length = 150)
    private String email;

    @Column(name = "is_primary", nullable = false)
    private boolean isPrimary = false;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() { createdAt = OffsetDateTime.now(); }

    @PreUpdate
    void onUpdate() { updatedAt = OffsetDateTime.now(); }

    public static Guardian from(UUID childId, GuardianDTO dto) {
        return Guardian.builder()
                .childId(childId)
                .fullName(dto.fullName())
                .relationship(dto.relationship())
                .phone(dto.phone())
                .educationLevel(dto.educationLevel())
                .dni(dto.dni())
                .email(dto.email())
                .isPrimary(dto.isPrimary())
                .build();
    }
}
