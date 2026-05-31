package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.ChildDTO;
import com.anemiaguard.patient.api.child.dto.EmpadronamientoRequest;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Guardian;
import com.anemiaguard.patient.domain.child.HouseholdData;
import com.anemiaguard.patient.domain.child.event.ChildEnrolledEvent;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.GuardianRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.HouseholdDataRepository;
import com.anemiaguard.patient.shared.mapper.ChildMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class EmpadronarNinoUseCase {

    private final ChildRepository childRepo;
    private final GuardianRepository guardianRepo;
    private final HouseholdDataRepository householdRepo;
    private final ApplicationEventPublisher events;
    private final ChildMapper mapper;

    public ChildDTO execute(EmpadronamientoRequest req, UUID promotorId) {
        Child child = Child.empadronar(req, promotorId);
        childRepo.save(child);

        if (req.guardians() != null) {
            req.guardians().forEach(g -> guardianRepo.save(Guardian.from(child.getId(), g)));
        }
        if (req.household() != null) {
            householdRepo.save(HouseholdData.builder()
                    .childId(child.getId())
                    .hasSafeWater(req.household().hasSafeWater())
                    .hasSanitation(req.household().hasSanitation())
                    .housingType(req.household().housingType())
                    .familySize(req.household().familySize())
                    .build());
        }

        events.publishEvent(new ChildEnrolledEvent(child.getId(), promotorId, Instant.now()));
        return mapper.toDTO(child);
    }
}
