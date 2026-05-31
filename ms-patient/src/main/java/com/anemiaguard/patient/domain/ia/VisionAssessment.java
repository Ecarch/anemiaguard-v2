package com.anemiaguard.patient.domain.ia;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "vision_assessments", schema = "ia")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class VisionAssessment {

    @Id @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "visit_id", unique = true, nullable = false, columnDefinition = "uuid")
    private UUID visitId;

    @Column(name = "image_id", nullable = false, columnDefinition = "uuid")
    private UUID imageId;

    @Column(name = "pallor_score", precision = 4, scale = 3)
    private BigDecimal pallorScore;

    @Column(name = "pallor_level", nullable = false, length = 20)
    private String pallorLevel;

    @Column(name = "confidence_score", precision = 4, scale = 3)
    private BigDecimal confidenceScore;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "model_version", length = 50)
    private String modelVersion;

    @Column(name = "assessed_at", updatable = false)
    private OffsetDateTime assessedAt;

    @PrePersist
    void onCreate() { assessedAt = OffsetDateTime.now(); }
}
