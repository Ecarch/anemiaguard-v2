package com.anemiaguard.patient.domain.referral;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "referrals", schema = "ia")
@Getter @Setter @Builder
@NoArgsConstructor @AllArgsConstructor
public class Referral {

    @Id @UuidGenerator
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "visit_id", nullable = false, columnDefinition = "uuid")
    private UUID visitId;

    @Column(name = "classification_id", columnDefinition = "uuid")
    private UUID classificationId;

    @Column(name = "referred_by_id", nullable = false, columnDefinition = "uuid")
    private UUID referredById;

    @Column(name = "health_center", length = 200)
    private String healthCenter;

    @Column(name = "referral_reason", columnDefinition = "text")
    private String referralReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReferralStatus status;

    @Column(name = "referred_at", updatable = false)
    private OffsetDateTime referredAt;

    @Column(name = "attended_at")
    private OffsetDateTime attendedAt;

    @PrePersist
    void onCreate() {
        referredAt = OffsetDateTime.now();
        if (status == null) status = ReferralStatus.PENDIENTE;
    }
}
