package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.CompletarVisitaRequest;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.domain.visit.VisitStatus;
import com.anemiaguard.patient.infrastructure.persistence.outbox.OutboxEvent;
import com.anemiaguard.patient.infrastructure.persistence.outbox.OutboxRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CompletarVisitaUseCase {

    private final VisitRepository visitRepo;
    private final OutboxRepository outboxRepo;

    public void execute(UUID visitId, CompletarVisitaRequest req) {
        Visit visit = visitRepo.findById(visitId)
                .orElseThrow(() -> new DomainException("visit.not-found", "Visita no encontrada: " + visitId));

        if (visit.getStatus() != VisitStatus.PENDIENTE) {
            throw new DomainException("visit.invalid-status",
                    "Solo se puede completar una visita en estado PENDIENTE");
        }

        visit.setWeightKg(req.weightKg());
        visit.setHeightCm(req.heightCm());
        if (req.notes() != null) visit.setNotes(req.notes());
        visit.setStatus(VisitStatus.PENDIENTE_IA);
        visitRepo.save(visit);

        String payload = "{\"visitId\":\"" + visitId + "\",\"childId\":\"" + visit.getChildId() + "\"}";
        outboxRepo.save(OutboxEvent.of("Visit", visitId, "ANALIZAR_CONJUNTIVA", payload));
    }
}
