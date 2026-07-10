package com.anemiaguard.patient.domain.visit;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "visits", schema = "clinical")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Visit {

    @Id
    @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "child_id", nullable = false, columnDefinition = "uuid")
    private UUID childId;

    @Column(name = "promotor_id", nullable = false, columnDefinition = "uuid")
    private UUID promotorId;

    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VisitStatus status = VisitStatus.PENDIENTE;

    @Column(name = "weight_kg", precision = 5, scale = 2)
    private BigDecimal weightKg;

    @Column(name = "height_cm", precision = 5, scale = 1)
    private BigDecimal heightCm;

    @Column(columnDefinition = "text")
    private String notes;

    // V005: hemoglobina y corrección MINSA RM 250-2017
    @Column(name = "hemoglobin_gdl", precision = 4, scale = 1)
    private BigDecimal hemoglobinGdl;

    @Column(name = "altitude_masl")
    private Integer altitudeMasl;

    // GENERATED ALWAYS AS STORED — PostgreSQL calcula el valor automáticamente
    @Column(name = "corrected_hb_gdl", precision = 4, scale = 1, insertable = false, updatable = false)
    private BigDecimal correctedHbGdl;

    @Column(name = "is_synced")
    private boolean isSynced = false;

    @Column(name = "sync_uuid", unique = true, columnDefinition = "uuid")
    private UUID syncUuid;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at")
    private OffsetDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = OffsetDateTime.now();
        if (visitDate == null) visitDate = LocalDate.now();
    }

    @PreUpdate
    void onUpdate() { updatedAt = OffsetDateTime.now(); }
}
