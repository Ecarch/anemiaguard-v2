package com.anemiaguard.patient.application.referral;

import com.anemiaguard.patient.api.referral.dto.CrearDerivacionRequest;
import com.anemiaguard.patient.api.referral.dto.ReferralDTO;
import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.referral.ReferralStatus;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import com.anemiaguard.patient.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CrearDerivacionManualUseCase {

    private final VisitRepository visitRepo;
    private final ReferralRepository referralRepo;
    private final ConsultarDerivacionesUseCase consultar;

    public ReferralDTO execute(CrearDerivacionRequest req, Authentication auth) {
        visitRepo.findById(req.visitId())
                .orElseThrow(() -> new ResourceNotFoundException("Visita no encontrada: " + req.visitId()));

        UUID referredById = UUID.fromString(auth.getName());

        Referral referral = Referral.builder()
                .visitId(req.visitId())
                .referredById(referredById)
                .healthCenter(req.healthCenter())
                .referralReason(req.referralReason())
                .status(ReferralStatus.PENDIENTE)
                .build();

        referralRepo.save(referral);
        return consultar.toDTO(referral);
    }
}
