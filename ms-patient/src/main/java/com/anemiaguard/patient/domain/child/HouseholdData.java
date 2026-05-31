package com.anemiaguard.patient.domain.child;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "household_data", schema = "clinical")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class HouseholdData {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "child_id", nullable = false, unique = true, columnDefinition = "uuid")
    private UUID childId;

    @Column(name = "has_safe_water")
    private Boolean hasSafeWater;

    @Column(name = "has_sanitation")
    private Boolean hasSanitation;

    @Column(name = "housing_type", length = 50)
    private String housingType;

    @Column(name = "family_size")
    private Short familySize;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    void onCreate() { createdAt = OffsetDateTime.now(); }
}
