"""
Prompt 8 acceptance tests — RAG pipeline (no real LLM or GPU required).
Verifies LCEL wiring: context + clinical vars both reach the prompt.
"""
from __future__ import annotations

import pytest
from unittest.mock import MagicMock, patch
from langchain_core.documents import Document

from ia_service.rag.pipeline import build_chain, build_retrieval_query, format_docs
from ia_service.rag.risk_classifier import RiskClassification, _extract_json, _parse_risk


# ── build_retrieval_query ─────────────────────────────────────────────────────

def test_build_query_includes_pallor_and_age():
    q = build_retrieval_query({"pallor_level": "severo", "age_days": 400})
    assert "severo" in q
    assert "13" in q  # 400/30.4 ≈ 13 meses


def test_build_query_handles_missing_keys():
    q = build_retrieval_query({})  # all keys missing — should not raise
    assert isinstance(q, str) and len(q) > 0


# ── format_docs ───────────────────────────────────────────────────────────────

def test_format_docs_empty_returns_message():
    assert "Sin fragmentos" in format_docs([])


def test_format_docs_includes_page_and_text():
    docs = [Document(page_content="Texto relevante NTS", metadata={"page": 5})]
    result = format_docs(docs)
    assert "Texto relevante NTS" in result
    assert "5" in result


# ── LCEL chain wiring ─────────────────────────────────────────────────────────

def test_chain_passes_context_and_clinical_vars_to_prompt():
    """
    Core test: verifies that after RunnablePassthrough.assign(context=...),
    both context AND all clinical variables reach the prompt.
    """
    from langchain_core.prompts import ChatPromptTemplate

    captured_inputs = {}

    # Fake LLM that captures what the prompt sends it
    class CaptureLLM:
        def invoke(self, messages, **kwargs):
            # messages is a list of BaseMessage — convert to string for inspection
            full_text = " ".join(str(m.content) for m in messages)
            captured_inputs["prompt_text"] = full_text
            return MagicMock(content='{"risk_level":"bajo","determinant_factors":[],'
                                     '"justification_text":"test","recommended_action":"test"}')

    # Fake retriever returning one doc
    class FakeRetriever:
        def invoke(self, query, **kwargs):
            return [Document(page_content="Fragmento NTS sobre anemia", metadata={"page": 1})]

    chain = build_chain(retriever=FakeRetriever(), llm=CaptureLLM())

    result = chain.invoke({
        "pallor_level":  "moderado",
        "pallor_score":  0.55,
        "age_days":      400,
        "weight_kg":     10.5,
        "height_cm":     78.0,
        "sex":           "M",
    })

    prompt_text = captured_inputs.get("prompt_text", "")

    # Context must be in the prompt
    assert "Fragmento NTS sobre anemia" in prompt_text, \
        "context must be injected into the prompt via RunnablePassthrough.assign"

    # Clinical variables must survive through the chain
    assert "moderado" in prompt_text, "pallor_level must reach the prompt"
    assert "400" in prompt_text,      "age_days must reach the prompt"
    assert "10.5" in prompt_text,     "weight_kg must reach the prompt"


# ── RiskClassification parsing ────────────────────────────────────────────────

def test_parse_valid_json():
    raw = '{"risk_level":"alto","determinant_factors":["palidez_severa"],' \
          '"justification_text":"riesgo alto","recommended_action":"derivar"}'
    result = _parse_risk(raw)
    assert result.risk_level == "alto"
    assert "palidez_severa" in result.determinant_factors


def test_parse_malformed_never_raises():
    result = _parse_risk("ERROR: el modelo entró en loop")
    assert isinstance(result, RiskClassification)
    assert result.risk_level == "moderado"  # fallback


def test_parse_invalid_risk_level_falls_back():
    raw = '{"risk_level":"extremo","determinant_factors":[],' \
          '"justification_text":"","recommended_action":""}'
    result = _parse_risk(raw)
    assert result.risk_level == "moderado"  # invalid → fallback
    assert result.justification_text.startswith("[BAJA_CONFIANZA]")


def test_parse_markdown_wrapped_json():
    raw = '```json\n{"risk_level":"bajo","determinant_factors":["normal"],' \
          '"justification_text":"ok","recommended_action":"rutina"}\n```'
    result = _parse_risk(raw)
    assert result.risk_level == "bajo"


# ── RiskClassification model ──────────────────────────────────────────────────

def test_risk_classification_valid_levels():
    for level in ("bajo", "moderado", "alto"):
        rc = RiskClassification(risk_level=level)
        assert rc.risk_level == level


def test_risk_classification_rejects_invalid_level():
    with pytest.raises(Exception):
        RiskClassification(risk_level="extremo")
