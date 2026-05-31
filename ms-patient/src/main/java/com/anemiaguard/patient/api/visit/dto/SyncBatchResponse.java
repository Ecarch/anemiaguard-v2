package com.anemiaguard.patient.api.visit.dto;

import java.util.List;

public record SyncBatchResponse(
        int created,
        int duplicates,
        List<SyncError> errors
) {
    public record SyncError(String syncUuid, String reason) {}
}
