package com.anemaguard.patient.application.visit;

import com.anemaguard.patient.api.visit.dto.RegistrarVisitaRequest;
import com.anemaguard.patient.api.visit.dto.VisitResponse;
import com.anemaguard.patient.domain.visit.Visit;
import com.anemaguard.patient.domain.visit.VisitStatus;
import com.anemaguard.patient.infrastructure.persistence.visit.VisitRepository;
import com.anemaguard.patient.shared.mapper.VisitMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class RegistrarVisitaUseCase {

    private final VisitRepository visitRepo;
    private final VisitMapper mapper;

    public VisitResponse execute(RegistrarVisitaRequest req, UUID promotorId) {
        Visit visit = Visit.builder()
                .childId(req.childId())
                .promotorId(promotorId)
                .visitDate(req.visitDate() != null ? req.visitDate() : LocalDate.now())
                .status(VisitStatus.PENDIENTE)
                .notes(req.notes())
                .syncUuid(req.syncUuid())
                .build();
        return mapper.toResponse(visitRepo.save(visit));
    }
}
