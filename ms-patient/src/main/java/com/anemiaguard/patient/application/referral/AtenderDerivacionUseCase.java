package com.anemiaguard.patient.application.referral;

import com.anemiaguard.patient.api.referral.dto.AtenderDerivacionRequest;
import com.anemiaguard.patient.api.referral.dto.ReferralDTO;
import com.anemiaguard.patient.domain.referral.ReferralStatus;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AtenderDerivacionUseCase {

    private final ReferralRepository referralRepo;

    public ReferralDTO atender(UUID referralId, AtenderDerivacionRequest req) {
        var referral = referralRepo.findById(referralId)
                .orElseThrow(() -> new DomainException("referral.not-found",
                        "Derivación no encontrada: " + referralId));

        if (referral.getStatus() == ReferralStatus.CANCELADO) {
            throw new DomainException("referral.cancelled",
                    "No se puede atender una derivación cancelada");
        }

        referral.setStatus(ReferralStatus.ATENDIDO);
        referral.setHealthCenter(req.healthCenter());
        referral.setAttendedAt(OffsetDateTime.now());
        referralRepo.save(referral);

        return new ReferralDTO(
                referral.getId(), referral.getVisitId(), null,
                referral.getClassificationId(), referral.getReferredById(),
                referral.getHealthCenter(), referral.getReferralReason(),
                referral.getStatus(), referral.getReferredAt(), referral.getAttendedAt()
        );
    }
}
