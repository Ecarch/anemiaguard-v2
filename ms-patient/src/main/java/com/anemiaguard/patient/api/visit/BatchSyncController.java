package com.anemiaguard.patient.api.visit;

import com.anemiaguard.patient.api.visit.dto.SyncBatchRequest;
import com.anemiaguard.patient.api.visit.dto.SyncBatchResponse;
import com.anemiaguard.patient.application.visit.SincronizarBatchUseCase;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/visitas")
@RequiredArgsConstructor
public class BatchSyncController {

    private final SincronizarBatchUseCase sincronizar;

    @PostMapping("/sync")
    @PreAuthorize("hasRole('PROMOTOR')")
    public ResponseEntity<SyncBatchResponse> syncBatch(
            @Valid @RequestBody SyncBatchRequest request,
            Authentication auth) {
        UUID promotorId = UUID.fromString(auth.getName());
        return ResponseEntity.status(HttpStatus.MULTI_STATUS)
                .body(sincronizar.execute(request, promotorId));
    }
}
