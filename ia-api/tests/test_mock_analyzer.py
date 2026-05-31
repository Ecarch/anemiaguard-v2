import pytest, asyncio
from ia_service.analyzers.mock_analyzer import MockAnalyzer

@pytest.mark.asyncio
async def test_mock_returns_deterministic_result():
    analyzer = MockAnalyzer()
    visit_id = "550e8400-e29b-41d4-a716-446655440000"
    result1 = await analyzer.analyze(visit_id)
    result2 = await analyzer.analyze(visit_id)
    assert result1.risk_level == result2.risk_level
    assert result1.pallor_level == result2.pallor_level

@pytest.mark.asyncio
async def test_mock_valid_enum_values():
    analyzer = MockAnalyzer()
    result = await analyzer.analyze("any-visit-id")
    assert result.risk_level in {"bajo", "moderado", "alto"}
    assert result.pallor_level in {"normal", "leve", "moderado", "severo"}
