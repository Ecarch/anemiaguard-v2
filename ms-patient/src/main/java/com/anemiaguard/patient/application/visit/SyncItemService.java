package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.SyncVisitaItem;
import com.anemiaguard.patient.domain.shared.DuplicateSyncUuidException;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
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
