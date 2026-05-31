package com.anemiaguard.patient.domain.ia.event;

import com.anemiaguard.patient.domain.ia.RiskLevel;
import com.anemiaguard.patient.domain.shared.DomainEvent;

import java.util.UUID;

public record RiskClassifiedEvent(UUID visitId, UUID classificationId, RiskLevel riskLevel)
        implements DomainEvent {
}
