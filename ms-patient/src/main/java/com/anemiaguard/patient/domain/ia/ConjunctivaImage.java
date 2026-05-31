package com.anemiaguard.patient.domain.ia;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "conjunctiva_images", schema = "ia")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class ConjunctivaImage {

    @Id @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "visit_id", nullable = false, columnDefinition = "uuid")
    private UUID visitId;

    @Column(name = "filename_hash", unique = true, nullable = false, length = 64)
    private String filenameHash;

    @Column(name = "storage_path", nullable = false, columnDefinition = "text")
    private String storagePath;

    @Column(name = "capture_quality_score", precision = 4, scale = 3)
    private BigDecimal captureQualityScore;

    @Column(name = "is_valid")
    private Boolean isValid;

    @Column(name = "uploaded_at", updatable = false)
    private OffsetDateTime uploadedAt;

    @PrePersist
    void onCreate() { uploadedAt = OffsetDateTime.now(); }
}
