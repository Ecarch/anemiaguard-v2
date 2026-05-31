"""
RealAnalyzer — uses Qwen2.5-VL-7B for conjunctiva pallor analysis.
Sprint 2B: risk derived provisionally from pallor (no RAG yet).
Sprint 2C: RAG pipeline replaces the provisional mapping.

IA_ANALYZER_MODE=real activates this analyzer in main.py lifespan.
"""
from __future__ import annotations

import logging
from typing import TYPE_CHECKING

from ia_service.analyzers.base import BaseAnalyzer, AnalysisResult
from ia_service.vision.conjunctiva_analyzer import analyze_conjunctiva
from ia_service.vision.pallor_classifier import classify_pallor
from ia_service.rag.risk_classifier import classify as rag_classify

if TYPE_CHECKING:
    from ia_service.db.clinical_read_repo import VisitInferenceData

logger = logging.getLogger(__name__)


class RealAnalyzer(BaseAnalyzer):
    """
    Full vision-based analyzer.
    Cold start: ~30s on first job (Qwen model load).
    Subsequent jobs: ~2-5s depending on GPU.
    """

    async def analyze(self, visit_data: "VisitInferenceData") -> AnalysisResult:
        visit_id = str(visit_data.visit_id)

        if visit_data.storage_path is None:
            logger.warning("visitId=%s sin imagen — usando resultado provisional", visit_id)
            return self._no_image_result(visit_id)

        logger.info("Iniciando análisis visual visitId=%s path=%s",
                    visit_id, visit_data.storage_path)

        pallor_result = await analyze_conjunctiva(visit_data.storage_path)
        pallor_level  = classify_pallor(pallor_result)

        # Sprint 2C RAG: replace provisional pallor→risk mapping with RAG chain
        risk_result    = await rag_classify(visit_data, pallor_result)
        risk_level     = risk_result.risk_level
        recommendation = risk_result.recommended_action

        logger.info(
            "Análisis completado visitId=%s pallor=%s (score=%.2f, conf=%.2f) risk=%s",
            visit_id, pallor_level, pallor_result.pallor_score,
            pallor_result.confidence, risk_level,
        )

        return AnalysisResult(
            pallor_level=pallor_level,
            pallor_score=pallor_result.pallor_score,
            risk_level=risk_level,
            determinant_factors=risk_result.determinant_factors,
            justification_text=(
                f"Visión: {pallor_result.observations} | RAG: {risk_result.justification_text}"
            ),
            recommended_action=recommendation,
            model_version="qwen2.5-vl-7b-instruct+rag",
            confidence_score=pallor_result.confidence,        # model confidence from vision
            normative_fragments=risk_result.normative_fragments,
        )

    @staticmethod
    def _no_image_result(visit_id: str) -> AnalysisResult:
        return AnalysisResult(
            pallor_level="moderado",
            pallor_score=0.5,
            risk_level="moderado",
            determinant_factors=["sin_imagen"],
            justification_text=(
                f"[SIN IMAGEN] No se encontró imagen de conjuntiva para visita {visit_id}. "
                "Resultado provisional — requiere imagen para análisis definitivo."
            ),
            recommended_action="Subir imagen de conjuntiva y repetir análisis.",
            model_version="qwen2.5-vl-7b-instruct",
            normative_fragments=[],  # no RAG run when there is no image
        )
