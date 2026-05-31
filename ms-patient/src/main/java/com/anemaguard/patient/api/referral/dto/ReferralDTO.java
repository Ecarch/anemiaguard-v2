package com.anemaguard.patient.api.referral.dto;

import com.anemaguard.patient.domain.ia.RiskLevel;
import com.anemaguard.patient.domain.referral.ReferralStatus;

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
