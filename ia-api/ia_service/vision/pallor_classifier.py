"""
Maps PallorAnalysisResult → validated pallor_level string.
Sprint 2B only: provisional risk derivation from pallor.
Sprint 2C will replace the risk mapping with the RAG pipeline.
"""
from __future__ import annotations

from ia_service.vision.conjunctiva_analyzer import PallorAnalysisResult

_VALID_PALLOR = {"normal", "leve", "moderado", "severo"}

# Provisional risk mapping (no RAG yet)
PALLOR_TO_RISK: dict[str, str] = {
    "normal":   "bajo",
    "leve":     "bajo",
    "moderado": "moderado",
    "severo":   "alto",
}


def classify_pallor(result: PallorAnalysisResult) -> str:
    """Returns a validated pallor_level string. Falls back to 'moderado'."""
    level = result.pallor_level.lower()
    return level if level in _VALID_PALLOR else "moderado"


def derive_risk_from_pallor(pallor_level: str) -> str:
    """
    Provisional risk derivation until RAG is available (Sprint 2C).
    normal|leve → bajo, moderado → moderado, severo → alto.
    """
    return PALLOR_TO_RISK.get(pallor_level.lower(), "moderado")


def recommendation_for_risk(risk: str) -> str:
    match risk:
        case "alto":
            return "Derivación urgente a establecimiento de salud (riesgo alto de anemia)"
        case "moderado":
            return "Control en 1 mes. Verificar suplementación de hierro según NTS-CRED."
        case _:
            return "Continuar controles regulares según NTS-CRED. Reforzar alimentación."
