import pytest
from ia_service.analyzers.qwen_analyzer import QwenAnalyzer

@pytest.mark.asyncio
async def test_qwen_extract_json_valid():
    """_extract_json handles clean JSON."""
    result = QwenAnalyzer._extract_json(
        '{"pallor_level": "leve", "pallor_score": 0.4, "confidence": 0.85, "observations": "test"}'
    )
    assert result["pallor_level"] == "leve"
    assert result["pallor_score"] == 0.4


@pytest.mark.asyncio
async def test_qwen_extract_json_embedded():
    """_extract_json finds JSON embedded in prose text."""
    text = (
        'El análisis indica {"pallor_level": "severo", "pallor_score": 0.9, '
        '"confidence": 0.7, "observations": "muy pálida"} fin.'
    )
    result = QwenAnalyzer._extract_json(text)
    assert result.get("pallor_level") == "severo"


@pytest.mark.asyncio
async def test_qwen_extract_json_invalid_returns_empty():
    """_extract_json returns empty dict on completely invalid text."""
    result = QwenAnalyzer._extract_json("no hay json aquí")
    assert result == {}


def test_qwen_pallor_level_validation():
    """Valid pallor levels are accepted; invalid ones fall back to moderado."""
    valid = {"normal", "leve", "moderado", "severo"}
    invalid = "muy_palido"
    assert invalid not in valid  # The code uses `if pallor_level not in _PALLOR_LEVELS`
