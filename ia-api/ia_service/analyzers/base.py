"""
Analyzer protocol and result types.
Prompt 4: analyze() takes a VisitInferenceData so the interface stays stable
when new clinical fields are added to clinical_read_repo.
"""
from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass, field

# Import here to avoid circular imports (db → analyzers would be circular)
from typing import TYPE_CHECKING
if TYPE_CHECKING:
    from ia_service.db.clinical_read_repo import VisitInferenceData


@dataclass
class AnalysisResult:
    pallor_level: str        # normal | leve | moderado | severo
    pallor_score: float
    risk_level: str          # bajo | moderado | alto  (lowercase — DB CHECK constraint)
    determinant_factors: list
    justification_text: str
    recommended_action: str
    model_version: str
    confidence_score: float = 0.5             # model confidence (0=requires human review)
    normative_fragments: list = field(default_factory=list)  # NTS-CRED fragments used in RAG


class BaseAnalyzer(ABC):

    @abstractmethod
    async def analyze(self, visit_data: "VisitInferenceData") -> AnalysisResult:
        """
        Produce an AnalysisResult from clinical visit data.
        visit_data.storage_path may be None (no image uploaded yet).
        visit_data.image_id may be None (no conjunctiva image stored).
        """
        ...
