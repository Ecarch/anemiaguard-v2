"""
Risk classifier: orchestrates retrieval → prompt → LLM → parse → RiskClassification.
"""
from __future__ import annotations

import json
import logging
import re
from typing import TYPE_CHECKING

from pydantic import BaseModel, field_validator

from ia_service.rag.pipeline import build_retrieval_query, format_docs, _PROMPT

if TYPE_CHECKING:
    from ia_service.db.clinical_read_repo import VisitInferenceData
    from ia_service.vision.conjunctiva_analyzer import PallorAnalysisResult

logger = logging.getLogger(__name__)

_VALID_RISK = {"bajo", "moderado", "alto"}


class RiskClassification(BaseModel):
    model_config = {"frozen": False}   # allow mutation after construction

    risk_level: str
    determinant_factors: list[str] = []
    justification_text: str = ""
    recommended_action: str = ""
    normative_fragments: list[str] = []   # NTS-CRED fragments used

    @field_validator("risk_level")
    @classmethod
    def normalise(cls, v: str) -> str:
        v = v.lower().strip()
        if v not in _VALID_RISK:
            raise ValueError(f"risk_level '{v}' not in {_VALID_RISK}")
        return v

    @classmethod
    def fallback(cls, reason: str = "") -> "RiskClassification":
        return cls(
            risk_level="moderado",
            determinant_factors=["clasificación_provisional"],
            justification_text=f"[BAJA_CONFIANZA] {reason}"[:200],
            recommended_action="Requiere revisión por profesional de salud.",
        )


def _extract_json(text: str) -> dict:
    text = re.sub(r"```(?:json)?\s*", "", text, flags=re.IGNORECASE).strip()
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        pass
    depth, start = 0, None
    for i, ch in enumerate(text):
        if ch == "{":
            depth += 1
            if start is None:
                start = i
        elif ch == "}":
            depth -= 1
            if depth == 0 and start is not None:
                try:
                    return json.loads(text[start : i + 1])
                except json.JSONDecodeError:
                    start = None
    return {}


def _parse_risk(raw: str) -> RiskClassification:
    data = _extract_json(raw)
    try:
        return RiskClassification(**data)
    except Exception as exc:
        logger.warning("Risk parse failed (%s) — raw: %r", exc, raw[:300])
        return RiskClassification.fallback(str(exc))


async def classify(
    visit_data: "VisitInferenceData",
    pallor_result: "PallorAnalysisResult",
) -> RiskClassification:
    """
    Run the RAG pipeline to classify anemia risk from clinical data + pallor result.
    Retrieval is performed separately so NTS-CRED fragments can be captured and
    attached to the returned RiskClassification.normative_fragments.
    Falls back gracefully if the LLM is unavailable.
    """
    import asyncio, datetime
    from langchain_openai import ChatOpenAI
    from langchain_core.output_parsers import StrOutputParser
    from ia_service.rag.retriever import NtsCREDRetriever
    from ia_service.config import settings

    age_days = (
        (datetime.date.today() - visit_data.birth_date).days
        if visit_data.birth_date else 0
    )

    input_dict = {
        "pallor_level":  pallor_result.pallor_level,
        "pallor_score":  round(pallor_result.pallor_score, 3),
        "age_days":      age_days,
        "weight_kg":     visit_data.weight_kg or "desconocido",
        "height_cm":     visit_data.height_cm or "desconocido",
        "sex":           visit_data.sex or "desconocido",
    }

    loop = asyncio.get_running_loop()

    try:
        # ── Step A: Retrieve fragments separately so we can capture them ──
        retriever = NtsCREDRetriever(k=5)
        docs = await loop.run_in_executor(
            None, lambda: retriever.invoke(build_retrieval_query(input_dict))
        )
        fragment_texts = [d.page_content for d in docs]
        context_str    = format_docs(docs)

        # ── Step B: Run prompt + LLM with pre-fetched context ─────────────
        # Inject 'context' directly so it doesn't go through retrieval again
        llm = ChatOpenAI(
            base_url=settings.llm_base_url,
            model=settings.llm_model,
            api_key="not-needed",
            temperature=0.1,
            max_tokens=512,
        )
        chain = _PROMPT | llm | StrOutputParser()
        input_with_context = {**input_dict, "context": context_str}

        raw = await loop.run_in_executor(
            None, lambda: chain.invoke(input_with_context)
        )
        logger.debug("RAG output: %r", raw[:300])

        result = _parse_risk(raw)
        result.normative_fragments = fragment_texts   # attach captured fragments
        return result

    except Exception as exc:
        logger.error("RAG classify failed: %s", exc, exc_info=True)
        fb = RiskClassification.fallback(str(exc))
        fb.normative_fragments = []
        return fb
