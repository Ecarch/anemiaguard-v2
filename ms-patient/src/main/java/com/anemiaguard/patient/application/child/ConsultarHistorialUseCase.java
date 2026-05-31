package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.visit.dto.VisitResponse;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import com.anemiaguard.patient.shared.mapper.VisitMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultarHistorialUseCase {

    private final VisitRepository visitRepo;
    private final VisitMapper mapper;

    public List<VisitResponse> execute(UUID childId) {
        return visitRepo.findByChildIdOrderByVisitDateDesc(childId)
                .stream().map(mapper::toResponse).toList();
    }
}
