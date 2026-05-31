package com.anemiaguard.patient.domain.shared;

/**
 * Marker interface for all domain events.
 * A sealed interface with cross-package permits requires a named module (module-info.java).
 * This project uses the unnamed module, so DomainEvent is a plain interface;
 * permitted subtypes are enforced by convention and ArchUnit rules.
 */
public interface DomainEvent {
}
