package com.anemiaguard.patient.application.visit;

import com.anemiaguard.patient.api.visit.dto.ResultadoIaDTO;
import com.anemiaguard.patient.domain.ia.VisionAssessment;
import com.anemiaguard.patient.domain.shared.DomainException;
import com.anemiaguard.patient.infrastructure.persistence.ia.ConjunctivaImageRepository;
import com.anemiaguard.patient.infrastructure.persistence.ia.RiskClassificationRepository;
import com.anemiaguard.patient.infrastructure.persistence.ia.VisionAssessmentRepository;
import com.anemiaguard.patient.infrastructure.persistence.visit.VisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultarResultadoIaUseCase {

    private final VisitRepository visitRepo;
    private final ConjunctivaImageRepository imageRepo;
    private final VisionAssessmentRepository assessmentRepo;
    private final RiskClassificationRepository riskRepo;

    public ResultadoIaDTO execute(UUID visitId) {
        visitRepo.findById(visitId)
                .orElseThrow(() -> new DomainException("visit.not-found",
                        "Visita no encontrada: " + visitId));

        var image      = imageRepo.findByVisitId(visitId).orElse(null);
        var assessment = assessmentRepo.findByVisitId(visitId).orElse(null);
        var risk       = riskRepo.findByVisitId(visitId).orElse(null);

        return new ResultadoIaDTO(
                visitId,
                resolveEstado(image, assessment, risk),

                image != null ? image.getId() : null,
                image != null ? image.getStoragePath() : null,
                image != null ? image.getCaptureQualityScore() : null,
                image != null ? image.getIsValid() : null,

                assessment != null ? assessment.getPallorScore() : null,
                assessment != null ? assessment.getPallorLevel() : null,
                assessment != null ? assessment.getConfidenceScore() : null,
                assessment != null ? confiabilidadNivel(assessment) : null,
                assessment != null ? sugerirRecaptura(assessment) : null,
                assessment != null ? assessment.getModelVersion() : null,
                assessment != null ? assessment.getAssessedAt() : null,

                risk != null ? risk.getId() : null,
                risk != null ? risk.getRiskLevel().name() : null,
                risk != null ? risk.getJustificationText() : null,
                risk != null ? risk.getRecommendedAction() : null,
                risk != null ? risk.getClassifiedAt() : null
        );
    }

    private String resolveEstado(Object image, Object assessment, Object risk) {
        if (risk != null) return "CLASIFICADO";
        if (assessment != null) return "EVALUADO";
        if (image != null) return "IMAGEN_SUBIDA";
        return "SIN_DATOS_IA";
    }

    // >= 0.7 → alta | 0.4–0.69 → media | < 0.4 → baja
    private String confiabilidadNivel(VisionAssessment assessment) {
        BigDecimal score = assessment.getConfidenceScore();
        if (score == null) return "baja";
        double v = score.doubleValue();
        if (v >= 0.70) return "alta";
        if (v >= 0.40) return "media";
        return "baja";
    }

    private Boolean sugerirRecaptura(VisionAssessment assessment) {
        return "baja".equals(confiabilidadNivel(assessment));
    }
}
