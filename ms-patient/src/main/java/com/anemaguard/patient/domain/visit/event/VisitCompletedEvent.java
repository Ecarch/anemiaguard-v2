package com.anemaguard.patient.domain.visit.event;

import com.anemaguard.patient.domain.shared.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record VisitCompletedEvent(UUID visitId, UUID childId, Instant occurredAt)
        implements DomainEvent {
}
