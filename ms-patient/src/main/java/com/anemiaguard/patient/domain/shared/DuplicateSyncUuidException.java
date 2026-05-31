package com.anemiaguard.patient.domain.shared;

import java.util.UUID;

public class DuplicateSyncUuidException extends DomainException {
    public DuplicateSyncUuidException(UUID syncUuid) {
        super("sync.duplicate", "syncUuid ya registrado: " + syncUuid);
    }
}
