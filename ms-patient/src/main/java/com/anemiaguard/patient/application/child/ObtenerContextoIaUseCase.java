package com.anemiaguard.patient.application.child;

import com.anemiaguard.patient.api.child.dto.DerivacionContextoDto;
import com.anemiaguard.patient.api.child.dto.NinoContextoIaResponse;
import com.anemiaguard.patient.api.child.dto.PrediccionHbDto;
import com.anemiaguard.patient.api.child.dto.VisitaContextoDto;
import com.anemiaguard.patient.domain.child.Child;
import com.anemiaguard.patient.domain.child.Guardian;
import com.anemiaguard.patient.domain.ia.RiskClassification;
import com.anemiaguard.patient.domain.ia.VisionAssessment;
import com.anemiaguard.patient.domain.referral.Referral;
import com.anemiaguard.patient.domain.visit.Visit;
import com.anemiaguard.patient.infrastructure.persistence.child.ChildRepository;
import com.anemiaguard.patient.infrastructure.persistence.child.GuardianRepository;
import com.anemiaguard.patient.infrastructure.persistence.ia.RiskClassificationRepository;
import com.anemiaguard.patient.infrastructure.persistence.ia.VisionAssessmentRepository;
import com.anemiaguard.patient.infrastructure.persistence.referral.ReferralRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import com.anemiaguard.patient.shared.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ObtenerContextoIaUseCase {

    private static final double HB_NORMAL_THRESHOLD = 11.0;
    private static final double SLOPE_TOLERANCE     = 0.005;

    private final ChildRepository              childRepo;
    private final GuardianRepository           guardianRepo;
    private final VisitRepository              visitRepo;
    private final VisionAssessmentRepository   assessmentRepo;
    private final RiskClassificationRepository riskRepo;
    private final ReferralRepository           referralRepo;

    public NinoContextoIaResponse execute(UUID ninoId) {
        Child child = childRepo.findById(ninoId)
                .orElseThrow(() -> new ResourceNotFoundException("Niño no encontrado: " + ninoId));

        List<Guardian> guardians = guardianRepo.findByChildId(ninoId);
        Guardian guardian = guardians.stream()
                .filter(g -> g.isPrimary())
                .findFirst()
                .orElse(guardians.isEmpty() ? null : guardians.get(0));

        List<Visit> rawVisits = visitRepo.findByChildIdOrderByVisitDateDesc(ninoId);

        List<VisitaContextoDto> visitaDtos = rawVisits.stream()
                .map(v -> toVisitaContexto(v,
                        assessmentRepo.findByVisitId(v.getId()).orElse(null),
                        riskRepo.findByVisitId(v.getId()).orElse(null)))
                .toList();

        List<UUID> visitIds = rawVisits.stream().map(Visit::getId).toList();
        List<DerivacionContextoDto> derivaciones = visitIds.isEmpty()
                ? List.of()
                : referralRepo.findByVisitIdIn(visitIds).stream()
                        .map(this::toDerivacionContexto)
                        .toList();

        long edadMeses = ChronoUnit.MONTHS.between(child.getBirthDate(), LocalDate.now());
        LocalDate ultimaEvaluacion = rawVisits.isEmpty() ? null : rawVisits.get(0).getVisitDate();
        PrediccionHbDto prediccion = calcularPrediccion(rawVisits);

        return new NinoContextoIaResponse(
                child.getId(),
                child.getCodigoNino(),
                child.getFirstName(),
                child.getLastName(),
                child.getBirthDate(),
                edadMeses,
                child.getSex().name(),
                child.getUbigeoCodigo(),
                child.getComunidad(),
                guardian != null ? guardian.getFullName() : null,
                guardian != null ? guardian.getRelationship() : null,
                guardian != null ? guardian.getPhone() : null,
                visitaDtos,
                visitaDtos.size(),
                ultimaEvaluacion,
                derivaciones,
                prediccion
        );
    }

    private VisitaContextoDto toVisitaContexto(Visit v, VisionAssessment a, RiskClassification r) {
        return new VisitaContextoDto(
                v.getId(),
                v.getVisitDate(),
                v.getHemoglobinGdl(),
                v.getCorrectedHbGdl(),
                v.getWeightKg(),
                v.getHeightCm(),
                v.getStatus().name(),
                a != null ? a.getPallorLevel() : null,
                a != null ? confiabilidadNivel(a) : null,
                r != null ? r.getRiskLevel().name() : null,
                r != null ? r.getRecommendedAction() : null
        );
    }

    private DerivacionContextoDto toDerivacionContexto(Referral r) {
        return new DerivacionContextoDto(
                r.getHealthCenter(),
                r.getStatus().name(),
                r.getReferredAt(),
                r.getAttendedAt()
        );
    }

    // >= 0.7 → alta | 0.4–0.69 → media | < 0.4 → baja — mismo criterio que ConsultarResultadoIaUseCase
    private String confiabilidadNivel(VisionAssessment a) {
        BigDecimal score = a.getConfidenceScore();
        if (score == null) return "baja";
        double v = score.doubleValue();
        if (v >= 0.70) return "alta";
        if (v >= 0.40) return "media";
        return "baja";
    }

    private PrediccionHbDto calcularPrediccion(List<Visit> visitsDesc) {
        // Revertir a ASC para el cálculo cronológico
        List<Visit> withHb = new ArrayList<>(visitsDesc);
        withHb.removeIf(v -> efectivaHb(v) == null);
        if (withHb.size() < 2) return null;

        // visits ya están en DESC, invertir para cálculo ASC
        Collections.reverse(withHb);

        LocalDate base = withHb.get(0).getVisitDate();
        int n = withHb.size();
        double sx = 0, sy = 0, sxy = 0, sxx = 0;

        for (Visit v : withHb) {
            double x = ChronoUnit.DAYS.between(base, v.getVisitDate());
            double y = efectivaHb(v).doubleValue();
            sx  += x;
            sy  += y;
            sxy += x * y;
            sxx += x * x;
        }

        double denom = n * sxx - sx * sx;
        if (denom == 0) return null;
        double slope = (n * sxy - sx * sy) / denom;

        double currentHb = efectivaHb(withHb.get(withHb.size() - 1)).doubleValue();
        String tendencia;
        Double semanasEstimadas = null;

        if (currentHb >= HB_NORMAL_THRESHOLD) {
            tendencia = "normal";
        } else if (slope > SLOPE_TOLERANCE) {
            tendencia = "mejorando";
            semanasEstimadas = (HB_NORMAL_THRESHOLD - currentHb) / slope / 7.0;
        } else if (slope < -SLOPE_TOLERANCE) {
            tendencia = "empeorando";
        } else {
            tendencia = "estable";
        }

        return new PrediccionHbDto(slope, semanasEstimadas, tendencia);
    }

    private BigDecimal efectivaHb(Visit v) {
        return v.getCorrectedHbGdl() != null ? v.getCorrectedHbGdl() : v.getHemoglobinGdl();
    }
}
