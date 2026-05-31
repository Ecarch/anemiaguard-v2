package com.anemaguard.patient.application.visit;

import com.anemaguard.patient.api.visit.dto.SyncVisitaItem;
import com.anemaguard.patient.domain.shared.DuplicateSyncUuidException;
import com.anemaguard.patient.domain.visit.Visit;
import com.anemaguard.patient.domain.visit.VisitStatus;
import com.anemaguard.patient.infrastructure.persistence.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SyncItemService {

    private final VisitRepository visitRepo;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processItem(SyncVisitaItem item, UUID promotorId) {
        if (visitRepo.existsBySyncUuid(item.syncUuid())) {
            throw new DuplicateSyncUuidException(item.syncUuid());
        }
        visitRepo.save(Visit.builder()
                .childId(item.childId())
                .promotorId(promotorId)
                .visitDate(item.visitDate())
                .status(VisitStatus.PENDIENTE)
                .syncUuid(item.syncUuid())
                .notes(item.notes())
                .weightKg(item.weightKg())
                .heightCm(item.heightCm())
                .build());
    }
}
