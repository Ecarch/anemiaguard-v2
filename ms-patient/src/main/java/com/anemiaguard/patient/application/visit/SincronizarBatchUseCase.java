package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.SyncBatchRequest;
import com.anemiaguard.patient.api.visit.dto.SyncBatchResponse;
import com.anemiaguard.patient.domain.shared.DuplicateSyncUuidException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class SincronizarBatchUseCase {

    private final SyncItemService syncItemService;

    public SyncBatchResponse execute(SyncBatchRequest req, UUID promotorId) {
        int created = 0;
        List<SyncBatchResponse.SyncError> errors = new ArrayList<>();

        for (var item : req.items()) {
            try {
                syncItemService.processItem(item, promotorId);
                created++;
            } catch (DuplicateSyncUuidException e) {
                errors.add(new SyncBatchResponse.SyncError(
                        item.syncUuid().toString(), "DUPLICATE: " + e.getMessage()));
            } catch (Exception e) {
                log.warn("Error procesando sync item {}: {}", item.syncUuid(), e.getMessage());
                errors.add(new SyncBatchResponse.SyncError(
                        item.syncUuid().toString(), e.getMessage()));
            }
        }

        return new SyncBatchResponse(created, 0, errors);
    }
}
