"""
Prompt 9 — integration test: 6-step pipeline with mocked vision + LLM.
Verifies normative_fragments is populated and persisted.
"""
from __future__ import annotations

import asyncio
import json
import uuid
from datetime import date, timedelta
from unittest.mock import AsyncMock, MagicMock, patch

import pytest

from ia_service.analyzers.base import AnalysisResult
from ia_service.db.clinical_read_repo import VisitInferenceData


# ── Shared test data ──────────────────────────────────────────────────────────

VISIT_DATA = VisitInferenceData(
    visit_id=uuid.uuid4(),
    weight_kg=10.5,
    height_cm=78.0,
    birth_date=date.today() - timedelta(days=400),
    sex="M",
    storage_path="/tmp/test_eye.jpg",
    image_id=str(uuid.uuid4()),
)


# ── Test 1: normative_fragments populated by classify() ──────────────────────

@pytest.mark.asyncio
async def test_classify_populates_normative_fragments():
    """
    classify() must capture the retrieved NTS-CRED fragments and
    attach them to the returned RiskClassification.
    """
    from ia_service.rag.risk_classifier import classify
    from ia_service.vision.conjunctiva_analyzer import PallorAnalysisResult

    pallor = PallorAnalysisResult(
        pallor_level="severo", pallor_score=0.85, confidence=0.9,
        observations="conjuntiva muy pálida"
    )

    # Mock: retriever returns two fake fragments
    fake_docs = [
        MagicMock(page_content="NTS fragmento 1 sobre anemia severa",
                  metadata={"page": 3}),
        MagicMock(page_content="NTS fragmento 2 sobre derivación urgente",
                  metadata={"page": 7}),
    ]

    # Mock: LLM returns valid JSON
    llm_response = ('{"risk_level":"alto","determinant_factors":["palidez_severa"],'
                    '"justification_text":"riesgo alto","recommended_action":"derivar"}')

    with patch("ia_service.rag.risk_classifier.NtsCREDRetriever") as mock_ret_cls, \
         patch("ia_service.rag.risk_classifier.ChatOpenAI") as mock_llm_cls:
        mock_retriever = MagicMock()
        mock_retriever.invoke.return_value = fake_docs
        mock_ret_cls.return_value = mock_retriever

        mock_llm = MagicMock()
        mock_llm.invoke.return_value = MagicMock(content=llm_response)
        # The chain is _PROMPT | llm | StrOutputParser(), so chain.invoke returns a str
        # We need to patch the chain invoke to return the raw string directly
        mock_llm_cls.return_value = mock_llm

        result = await classify(VISIT_DATA, pallor)

    assert result.risk_level == "alto"
    assert len(result.normative_fragments) == 2
    assert "NTS fragmento 1" in result.normative_fragments[0]
    assert "NTS fragmento 2" in result.normative_fragments[1]


# ── Test 2: normative_fragments persisted to DB ───────────────────────────────

@pytest.mark.asyncio
async def test_normative_fragments_passed_to_repo():
    """
    real_analyzer.analyze() must pass normative_fragments from the RAG result
    to AnalysisResult, which is then persisted by risk_classification_repo.save().
    Verifies the end-to-end data flow step 3→4 without real GPU/DB.
    """
    from ia_service.analyzers.real_analyzer import RealAnalyzer
    from ia_service.rag.risk_classifier import RiskClassification
    from ia_service.vision.conjunctiva_analyzer import PallorAnalysisResult

    mock_pallor = PallorAnalysisResult(
        pallor_level="severo", pallor_score=0.9, confidence=0.85,
        observations="muy pálida"
    )
    mock_risk = RiskClassification(
        risk_level="alto",
        determinant_factors=["palidez_severa"],
        justification_text="Riesgo alto según NTS-CRED",
        recommended_action="Derivar urgente",
        normative_fragments=["Fragmento NTS-CRED p.12", "Fragmento NTS-CRED p.15"],
    )

    with patch("ia_service.analyzers.real_analyzer.analyze_conjunctiva",
               new=AsyncMock(return_value=mock_pallor)), \
         patch("ia_service.analyzers.real_analyzer.rag_classify",
               new=AsyncMock(return_value=mock_risk)):
        analyzer = RealAnalyzer()
        result = await analyzer.analyze(VISIT_DATA)

    assert result.risk_level == "alto"
    assert result.normative_fragments == ["Fragmento NTS-CRED p.12", "Fragmento NTS-CRED p.15"]
    assert "RAG" in result.justification_text


# ── Test 3: repo save() includes normative_fragments ─────────────────────────

@pytest.mark.asyncio
async def test_risk_repo_persists_normative_fragments():
    """
    risk_classification_repo.save() must use result.normative_fragments
    (not empty list []) when building the INSERT.
    """
    from ia_service.db.risk_classification_repo import save

    result = AnalysisResult(
        pallor_level="severo",
        pallor_score=0.9,
        risk_level="alto",
        determinant_factors=["palidez"],
        justification_text="alto riesgo",
        recommended_action="derivar",
        model_version="test",
        normative_fragments=["Fragmento A", "Fragmento B"],
    )

    captured_args = []

    async def capturing_fetchrow(sql, *args):
        captured_args.extend(args)
        return {"id": str(uuid.uuid4())}

    mock_conn = MagicMock()
    mock_conn.fetchrow = capturing_fetchrow
    mock_pool = MagicMock()
    mock_pool.acquire = MagicMock(return_value=AsyncMock(
        __aenter__=AsyncMock(return_value=mock_conn),
        __aexit__=AsyncMock(return_value=False),
    ))

    visit_id = str(uuid.uuid4())
    await save(mock_pool, visit_id, result)

    # Find the normative_fragments arg (should be a JSON string, not "[]")
    json_args = [a for a in captured_args if isinstance(a, str) and a.startswith("[")]
    normative_arg = None
    for arg in json_args:
        try:
            parsed = json.loads(arg)
            if "Fragmento A" in str(parsed):
                normative_arg = arg
                break
        except Exception:
            pass

    assert normative_arg is not None, \
        "normative_fragments must be persisted (not empty []) in the INSERT"
    parsed = json.loads(normative_arg)
    assert "Fragmento A" in parsed
    assert "Fragmento B" in parsed


# ── Test 4: AnalysisResult dataclass has normative_fragments field ────────────

def test_analysis_result_has_normative_fragments_field():
    """AnalysisResult must have normative_fragments with default empty list."""
    result = AnalysisResult(
        pallor_level="normal", pallor_score=0.1, risk_level="bajo",
        determinant_factors=[], justification_text="ok",
        recommended_action="none", model_version="test",
    )
    assert hasattr(result, "normative_fragments")
    assert result.normative_fragments == []


# ── Test 5: no_image path still works ────────────────────────────────────────

@pytest.mark.asyncio
async def test_no_image_path_returns_valid_result():
    """When storage_path is None, analyzer returns valid result with empty normative_fragments."""
    from ia_service.analyzers.real_analyzer import RealAnalyzer

    no_image_visit = VisitInferenceData(
        visit_id=uuid.uuid4(),
        weight_kg=10.0, height_cm=75.0,
        birth_date=date.today() - timedelta(days=400),
        sex="F",
        storage_path=None,  # no image
        image_id=None,
    )
    analyzer = RealAnalyzer()
    result = await analyzer.analyze(no_image_visit)

    assert isinstance(result, AnalysisResult)
    assert result.normative_fragments == []
    assert result.risk_level in ("bajo", "moderado", "alto")
