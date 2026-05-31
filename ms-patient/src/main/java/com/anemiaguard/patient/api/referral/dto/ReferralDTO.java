package com.anemiaguard.patient.api.referral.dto;

import com.anemiaguard.patient.domain.ia.RiskLevel;
import com.anemiaguard.patient.domain.referral.ReferralStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ReferralDTO(
        UUID id,
        UUID visitId,
        UUID childId,
        UUID classificationId,
        UUID referredById,
        String healthCenter,
        String referralReason,
        ReferralStatus status,
        OffsetDateTime referredAt,
        OffsetDateTime attendedAt
) {}
