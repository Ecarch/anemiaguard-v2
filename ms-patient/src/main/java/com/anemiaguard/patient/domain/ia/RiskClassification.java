package com.anemiaguard.patient.domain.ia;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "risk_classifications", schema = "ia")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class RiskClassification {

    @Id @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "visit_id", unique = true, nullable = false, columnDefinition = "uuid")
    private UUID visitId;

    @Convert(converter = RiskLevelConverter.class)
    @Column(name = "risk_level", nullable = false, length = 20)
    private RiskLevel riskLevel;

    @Column(name = "determinant_factors", nullable = false, columnDefinition = "jsonb")
    private String determinantFactors;

    @Column(name = "justification_text", columnDefinition = "text")
    private String justificationText;

    @Column(name = "normative_fragments", nullable = false, columnDefinition = "jsonb")
    private String normativeFragments;

    @Column(name = "recommended_action", columnDefinition = "text")
    private String recommendedAction;

    @Column(name = "model_version", length = 50)
    private String modelVersion;

    @Column(name = "classified_at", updatable = false)
    private OffsetDateTime classifiedAt;

    @PrePersist
    void onCreate() { classifiedAt = OffsetDateTime.now(); }
}
