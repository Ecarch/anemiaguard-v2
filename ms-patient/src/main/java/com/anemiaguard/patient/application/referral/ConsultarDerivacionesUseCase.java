package com.anemiaguard.patient.application.referral;

import com.anemiaguard.patient.api.referral.dto.ReferralDTO;
import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.referral.ReferralStatus;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultarDerivacionesUseCase {

    private final ReferralRepository referralRepo;
    private final VisitRepository visitRepo;

    public Page<ReferralDTO> listar(ReferralStatus status, Pageable pageable) {
        Page<Referral> page = status != null
                ? referralRepo.findByStatus(status, pageable)
                : referralRepo.findAllBy(pageable);
        return page.map(this::toDTO);
    }

    public List<ReferralDTO> porNino(UUID childId) {
        List<UUID> visitIds = visitRepo.findByChildIdOrderByVisitDateDesc(childId)
                .stream().map(v -> v.getId()).toList();
        return referralRepo.findByVisitIdIn(visitIds)
                .stream().map(this::toDTO).toList();
    }

    ReferralDTO toDTO(Referral r) {
        return new ReferralDTO(
                r.getId(), r.getVisitId(), null,
                r.getClassificationId(), r.getReferredById(),
                r.getHealthCenter(), r.getReferralReason(),
                r.getStatus(), r.getReferredAt(), r.getAttendedAt()
        );
    }
}
