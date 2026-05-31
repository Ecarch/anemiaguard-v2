"""
MockAnalyzer — deterministic results without GPU.
Prompt 4: signature updated to analyze(visit_data) → AnalysisResult.
"""
from __future__ import annotations

import hashlib
from ia_service.analyzers.base import BaseAnalyzer, AnalysisResult

from typing import TYPE_CHECKING
if TYPE_CHECKING:
    from ia_service.db.clinical_read_repo import VisitInferenceData


class MockAnalyzer(BaseAnalyzer):
    """
    Returns deterministic mock results without loading any model.
    IA_ANALYZER_MODE=mock (default). Rotates through levels by MD5(visitId) % 4.
    """

    PALLOR_LEVELS = ["normal", "leve", "moderado", "severo"]
    RISK_LEVELS   = ["bajo",   "bajo",  "moderado", "alto"]   # weighted toward bajo

    async def analyze(self, visit_data: "VisitInferenceData") -> AnalysisResult:
        visit_id = str(visit_data.visit_id)
        idx = int(hashlib.md5(visit_id.encode()).hexdigest(), 16) % 4
        pallor = self.PALLOR_LEVELS[idx]
        risk   = self.RISK_LEVELS[idx]

        return AnalysisResult(
            pallor_level=pallor,
            pallor_score=round(0.1 + idx * 0.25, 2),
            risk_level=risk,
            determinant_factors=["mock_factor_1", "mock_factor_2"],
            justification_text=(
                f"[MOCK] pallor={pallor} | visitId={visit_id}"
            ),
            recommended_action="[MOCK] Consultar con profesional de salud.",
            model_version="mock-v0.1",
        )
