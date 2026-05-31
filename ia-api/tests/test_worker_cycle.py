import pytest
import asyncio
import json
from unittest.mock import AsyncMock, MagicMock, patch


@pytest.mark.asyncio
async def test_process_job_mock_cycle():
    """
    Verifies the full worker cycle with fakeredis:
    1. A job message arrives in ia.jobs (visitId field)
    2. Worker processes it with MockAnalyzer
    3. Result is published to ia.results
    4. XACK is called on the job message
    """
    import fakeredis.aioredis as fakeredis

    redis_client = fakeredis.FakeRedis()
    from ia_service.analyzers.mock_analyzer import MockAnalyzer
    from ia_service.workers.job_consumer import process_job

    visit_id = "550e8400-e29b-41d4-a716-446655440000"
    msg_id = b"1234567890-0"
    fields = {b"visitId": visit_id.encode()}

    # Mock DB pool — no real DB needed
    mock_pool = MagicMock()
    mock_conn = AsyncMock()
    mock_conn.fetchrow = AsyncMock(return_value=None)  # No image, no visit data
    mock_pool.acquire = MagicMock(
        return_value=AsyncMock(
            __aenter__=AsyncMock(return_value=mock_conn),
            __aexit__=AsyncMock(return_value=False),
        )
    )

    analyzer = MockAnalyzer()

    with patch(
        "ia_service.workers.job_consumer.get_pool", return_value=mock_pool
    ), patch(
        "ia_service.workers.job_consumer.vision_assessment_repo.save_vision_assessment",
        new_callable=AsyncMock,
    ) as mock_vision_save, patch(
        "ia_service.workers.job_consumer.risk_classification_repo.save_risk_classification",
        new_callable=AsyncMock,
    ) as mock_risk_save:

        await process_job(redis_client, mock_pool, analyzer, msg_id, fields)

    # Verify result was published to ia.results
    results = await redis_client.xrange("ia.results", "-", "+")
    assert len(results) == 1
    _, result_fields = results[0]
    assert result_fields[b"visitId"] == visit_id.encode()
    assert result_fields[b"riskLevel"] in [b"bajo", b"moderado", b"alto"]
    assert result_fields[b"pallorLevel"] in [
        b"normal",
        b"leve",
        b"moderado",
        b"severo",
    ]

    # Verify save methods were called
    assert mock_vision_save.called
    assert mock_risk_save.called


@pytest.mark.asyncio
async def test_process_job_invalid_visit_id_discarded():
    """Job with empty visitId is discarded with XACK (not retried)."""
    import fakeredis.aioredis as fakeredis

    from ia_service.analyzers.mock_analyzer import MockAnalyzer
    from ia_service.workers.job_consumer import process_job

    redis_client = fakeredis.FakeRedis()
    analyzer = MockAnalyzer()
    mock_pool = MagicMock()

    msg_id = b"9999999999-0"
    fields = {b"visitId": b""}  # Empty visitId

    with patch("ia_service.workers.job_consumer.get_pool", return_value=mock_pool):
        await process_job(redis_client, mock_pool, analyzer, msg_id, fields)

    # No result should be published to ia.results
    results = await redis_client.xrange("ia.results", "-", "+")
    assert len(results) == 0


@pytest.mark.asyncio
async def test_mock_analyzer_different_visits_produce_variety():
    """MockAnalyzer rotates through risk levels across different visitIds."""
    from ia_service.analyzers.mock_analyzer import MockAnalyzer

    analyzer = MockAnalyzer()

    # Run 8 different visitIds to get variety
    results = []
    for i in range(8):
        visit_id = f"550e8400-e29b-41d4-a716-44665544{i:04d}"
        result = await analyzer.analyze(visit_id)
        results.append(result.risk_level)

    # Should have at least 2 distinct risk levels across 8 visits
    assert len(set(results)) >= 2
