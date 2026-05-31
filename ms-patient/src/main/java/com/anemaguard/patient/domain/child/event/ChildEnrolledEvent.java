package com.anemaguard.patient.domain.child.event;

import com.anemaguard.patient.domain.shared.DomainEvent;

import java.time.Instant;
import java.util.UUID;

public record ChildEnrolledEvent(UUID childId, UUID promotorId, Instant occurredAt)
        implements DomainEvent {
}
