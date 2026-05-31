"""
Prompt 6 acceptance tests — vision parser (GPU-free).

Tests the JSON extraction + PallorAnalysisResult parsing logic
without loading the actual Qwen model.
"""
from __future__ import annotations

import pytest
from ia_service.vision.conjunctiva_analyzer import (
    PallorAnalysisResult,
    _extract_json,
    _parse_pallor,
)
from ia_service.vision.pallor_classifier import (
    classify_pallor,
    derive_risk_from_pallor,
    recommendation_for_risk,
)


# ── _extract_json ─────────────────────────────────────────────────────────────

class TestExtractJson:

    def test_clean_json(self):
        raw = '{"pallor_level":"leve","pallor_score":0.35,"confidence":0.88,"observations":"ok"}'
        data = _extract_json(raw)
        assert data["pallor_level"] == "leve"
        assert data["pallor_score"] == pytest.approx(0.35)

    def test_json_with_markdown_fences(self):
        raw = '```json\n{"pallor_level":"severo","pallor_score":0.9,"confidence":0.7,"observations":"muy pálida"}\n```'
        data = _extract_json(raw)
        assert data["pallor_level"] == "severo"

    def test_json_buried_in_prose(self):
        raw = 'Aquí está mi análisis: {"pallor_level":"normal","pallor_score":0.1,"confidence":0.95,"observations":"sana"} fin.'
        data = _extract_json(raw)
        assert data["pallor_level"] == "normal"
        assert data["confidence"] == pytest.approx(0.95)

    def test_malformed_json_returns_empty_dict(self):
        raw = "Este modelo está loco y no devolvió JSON"
        data = _extract_json(raw)
        assert data == {}

    def test_partial_json_returns_empty(self):
        raw = '{"pallor_level": "moderado", "pallor_score'  # truncated
        data = _extract_json(raw)
        assert data == {}

    def test_nested_braces_handled(self):
        raw = '{"pallor_level":"leve","pallor_score":0.4,"confidence":0.8,"observations":{"note":"some inner dict"}}'
        # Outer object should be extracted even with nested
        data = _extract_json(raw)
        assert data.get("pallor_level") == "leve"


# ── _parse_pallor ─────────────────────────────────────────────────────────────

class TestParsePallor:

    def test_valid_response_parses_correctly(self):
        raw = '{"pallor_level":"moderado","pallor_score":0.55,"confidence":0.82,"observations":"palidez leve"}'
        result = _parse_pallor(raw)
        assert result.pallor_level == "moderado"
        assert result.pallor_score == pytest.approx(0.55)
        assert result.confidence == pytest.approx(0.82)
        assert result.observations == "palidez leve"

    def test_invalid_pallor_level_falls_back(self):
        """Unknown pallor_level should produce low-confidence fallback, not exception."""
        raw = '{"pallor_level":"unknown_value","pallor_score":0.5,"confidence":0.5,"observations":""}'
        result = _parse_pallor(raw)
        assert isinstance(result, PallorAnalysisResult)
        assert result.confidence == pytest.approx(0.0)   # signals human review

    def test_completely_malformed_never_raises(self):
        """Total garbage input must not propagate an exception."""
        result = _parse_pallor("ERROR: CUDA out of memory !!!")
        assert isinstance(result, PallorAnalysisResult)
        assert result.confidence == pytest.approx(0.0)

    def test_scores_clamped_to_01(self):
        """Scores outside [0,1] get clamped by the validator."""
        raw = '{"pallor_level":"normal","pallor_score":1.5,"confidence":-0.1,"observations":""}'
        result = _parse_pallor(raw)
        assert result.pallor_score == pytest.approx(1.0)
        assert result.confidence  == pytest.approx(0.0)

    def test_all_four_pallor_levels_accepted(self):
        for level in ("normal", "leve", "moderado", "severo"):
            raw = f'{{"pallor_level":"{level}","pallor_score":0.5,"confidence":0.9,"observations":""}}'
            result = _parse_pallor(raw)
            assert result.pallor_level == level

    def test_empty_string_falls_back(self):
        result = _parse_pallor("")
        assert result.confidence == pytest.approx(0.0)

    def test_markdown_around_json_handled(self):
        raw = "Análisis completado.\n```json\n{\"pallor_level\":\"leve\",\"pallor_score\":0.3,\"confidence\":0.75,\"observations\":\"algo\"}\n```"
        result = _parse_pallor(raw)
        assert result.pallor_level == "leve"
        assert result.confidence > 0


# ── PallorClassifier ──────────────────────────────────────────────────────────

class TestPallorClassifier:

    def test_classify_returns_valid_level(self):
        result = PallorAnalysisResult(
            pallor_level="severo", pallor_score=0.9, confidence=0.8
        )
        assert classify_pallor(result) == "severo"

    def test_classify_unknown_returns_moderado(self):
        result = PallorAnalysisResult(
            pallor_level="moderado",   # already normalised by validator
            pallor_score=0.5, confidence=0.0,
            observations="[LOW_CONFIDENCE]",
        )
        assert classify_pallor(result) == "moderado"

    def test_risk_mapping_normal_is_bajo(self):
        assert derive_risk_from_pallor("normal") == "bajo"

    def test_risk_mapping_leve_is_bajo(self):
        assert derive_risk_from_pallor("leve") == "bajo"

    def test_risk_mapping_moderado_is_moderado(self):
        assert derive_risk_from_pallor("moderado") == "moderado"

    def test_risk_mapping_severo_is_alto(self):
        assert derive_risk_from_pallor("severo") == "alto"

    def test_recommendation_alto_mentions_derivacion(self):
        rec = recommendation_for_risk("alto")
        assert "derivación" in rec.lower() or "urgente" in rec.lower()


# ── Singleton behaviour (no GPU) ──────────────────────────────────────────────

def test_model_not_loaded_at_import():
    """Model singleton must NOT load at module import time."""
    from ia_service.vision.model_loader import is_loaded
    assert is_loaded() is False, \
        "Model must load lazily (on first inference), not at import"
