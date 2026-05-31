"""
Prompt 4 integration tests — full async cycle without real IA.

Uses:
  - fakeredis.aioredis for Redis Streams (ia.jobs, ia.results, ia.dlq)
  - testcontainers PostgreSQL for clinical.* and ia.* tables (reuses SETUP_SQL from test_db_repos)

Tests:
  1. Publish visitId to ia.jobs → worker processes → message in ia.results
     → ia.results has visitId/riskLevel/pallorLevel → message is XACK'd (XPENDING empty)
     → rows exist in ia.risk_classifications.
  2. Unknown visitId → ends in ia.dlq without infinite loop.
"""
from __future__ import annotations

import asyncio
import uuid
from datetime import date, timedelta

import asyncpg
import fakeredis.aioredis as fakeredis
import pytest
import pytest_asyncio

# Reuse DB setup from test_db_repos.py
from tests.test_db_repos import SETUP_SQL, _seed_visit
from testcontainers.postgres import PostgresContainer

from ia_service.analyzers.mock_analyzer import MockAnalyzer
from ia_service.workers.job_consumer import process_job
from ia_service.config import settings


# ── Fixtures ──────────────────────────────────────────────────────────────────

@pytest.fixture(scope="module")
def pg_dsn_module():
    with PostgresContainer("postgres:16-alpine") as pg:
        dsn = pg.get_connection_url().replace("postgresql+psycopg2", "postgresql")
        yield dsn


@pytest_asyncio.fixture(scope="module")
async def db_pool(pg_dsn_module):
    pool = await asyncpg.create_pool(pg_dsn_module, min_size=1, max_size=5)
    async with pool.acquire() as conn:
        await conn.execute(SETUP_SQL)
    yield pool
    await pool.close()


@pytest_asyncio.fixture
async def redis_client():
    """In-memory Redis — resets between tests via new FakeRedis instance."""
    client = fakeredis.FakeRedis()
    yield client
    await client.aclose()


@pytest_asyncio.fixture
async def analyzer():
    return MockAnalyzer()


# ── Helper ────────────────────────────────────────────────────────────────────

async def _publish_job(redis_client, visit_id: str) -> bytes:
    """Simulate Java publishing to ia.jobs. Returns the message id."""
    msg_id = await redis_client.xadd(settings.jobs_stream, {b"visitId": visit_id.encode()})
    # Create consumer group so XPENDING works
    try:
        await redis_client.xgroup_create(
            settings.jobs_stream, settings.consumer_group, id="0", mkstream=False
        )
    except Exception:
        pass
    return msg_id


async def _deliver_to_consumer(redis_client, msg_id: bytes) -> tuple[bytes, dict]:
    """
    Simulate XREADGROUP delivery: moves the message from the stream to the PEL
    of our consumer group so process_job can XACK it.
    fakeredis supports xreadgroup.
    """
    messages = await redis_client.xreadgroup(
        settings.consumer_group,
        settings.consumer_name,
        {settings.jobs_stream: "0"},  # read from beginning
        count=10,
    )
    if not messages:
        return msg_id, {}
    for _stream, msgs in messages:
        for mid, fields in msgs:
            if mid == msg_id:
                return mid, fields
    return msg_id, {}


# ── Test 1: full cycle ─────────────────────────────────────────────────────────

@pytest.mark.asyncio
async def test_full_cycle_mock_analyzer(redis_client, db_pool, analyzer):
    """
    Publish visitId to ia.jobs → process_job → ia.results has the message
    → XPENDING is empty → risk_classification row exists.
    """
    import fakeredis.aioredis as fakeredis_mod

    _, visit_id = await _seed_visit(db_pool)

    # Publish and deliver the job message
    msg_id = await _publish_job(redis_client, visit_id)
    mid, fields = await _deliver_to_consumer(redis_client, msg_id)

    if not fields:
        # Re-read if first xreadgroup got it
        messages = await redis_client.xreadgroup(
            settings.consumer_group, settings.consumer_name,
            {settings.jobs_stream: ">"}, count=5,
        )
        for _s, msgs in (messages or []):
            for mid2, f2 in msgs:
                mid, fields = mid2, f2
                break

    # Override pool getter to use our test pool
    import ia_service.db.connection as conn_mod
    original_get_pool = conn_mod.get_pool
    conn_mod.get_pool = lambda: asyncio.coroutine(lambda: db_pool)()

    try:
        await process_job(redis_client, analyzer, mid, fields)
    finally:
        conn_mod.get_pool = original_get_pool

    # ── Assert 1: ia.results has the message ─────────────────────────────────
    results = await redis_client.xrange(settings.results_stream, "-", "+")
    assert len(results) >= 1, "ia.results should have at least one message"

    result_fields = results[-1][1]
    assert result_fields[b"visitId"] == visit_id.encode()
    assert result_fields[b"riskLevel"] in [b"bajo", b"moderado", b"alto"]
    assert result_fields[b"pallorLevel"] in [b"normal", b"leve", b"moderado", b"severo"]

    # ── Assert 2: message is XACKed (not in PEL) ─────────────────────────────
    pending = await redis_client.xpending_range(
        settings.jobs_stream, settings.consumer_group, min="-", max="+", count=100
    )
    pending_ids = [p["message_id"] for p in pending]
    assert mid not in pending_ids, "Message should be XACKed after successful processing"

    # ── Assert 3: DB row exists ───────────────────────────────────────────────
    async with db_pool.acquire() as conn:
        count = await conn.fetchval(
            "SELECT COUNT(*) FROM ia.risk_classifications WHERE visit_id = $1::uuid",
            visit_id,
        )
    assert count == 1, "risk_classification row must exist after processing"


# ── Test 2: unknown visitId → ia.dlq ─────────────────────────────────────────

@pytest.mark.asyncio
async def test_unknown_visit_id_goes_to_dlq(redis_client, db_pool, analyzer):
    """
    A visitId that doesn't exist in clinical.visits must end in ia.dlq
    without retrying indefinitely.
    """
    unknown_visit_id = str(uuid.uuid4())
    msg_id = await _publish_job(redis_client, unknown_visit_id)
    _, fields = await _deliver_to_consumer(redis_client, msg_id)

    if not fields:
        messages = await redis_client.xreadgroup(
            settings.consumer_group, settings.consumer_name,
            {settings.jobs_stream: ">"}, count=5,
        )
        for _s, msgs in (messages or []):
            for mid2, f2 in msgs:
                msg_id, fields = mid2, f2
                break

    import ia_service.db.connection as conn_mod
    original_get_pool = conn_mod.get_pool
    conn_mod.get_pool = lambda: asyncio.coroutine(lambda: db_pool)()

    try:
        await process_job(redis_client, analyzer, msg_id, fields)
    finally:
        conn_mod.get_pool = original_get_pool

    # ── Assert: message moved to ia.dlq ──────────────────────────────────────
    dlq_messages = await redis_client.xrange(settings.dlq_stream, "-", "+")
    dlq_visit_ids = [m[1].get(b"visitId", b"").decode() for m in dlq_messages]
    assert unknown_visit_id in dlq_visit_ids, \
        f"Unknown visitId should be in DLQ. DLQ contents: {dlq_visit_ids}"

    # ── Assert: original message is XACKed (not pending forever) ─────────────
    pending = await redis_client.xpending_range(
        settings.jobs_stream, settings.consumer_group, min="-", max="+", count=100
    )
    pending_ids = [p["message_id"] for p in pending]
    assert msg_id not in pending_ids, "Message should be ACKed even when going to DLQ"


# ── Test 3: result_publisher produces correct fields ─────────────────────────

@pytest.mark.asyncio
async def test_result_publisher_fields(redis_client):
    """result_publisher.publish writes the 3 expected fields."""
    from ia_service.workers.result_publisher import publish
    from ia_service.analyzers.base import AnalysisResult

    result = AnalysisResult(
        pallor_level="leve", pallor_score=0.35, risk_level="bajo",
        determinant_factors=[], justification_text="test",
        recommended_action="none", model_version="mock",
    )
    await publish(redis_client, "test-visit-id", result)

    msgs = await redis_client.xrange(settings.results_stream, "-", "+")
    assert len(msgs) == 1
    fields = msgs[0][1]
    assert fields[b"visitId"] == b"test-visit-id"
    assert fields[b"riskLevel"] == b"bajo"
    assert fields[b"pallorLevel"] == b"leve"


# ── Test 4: MockAnalyzer determinism ─────────────────────────────────────────

@pytest.mark.asyncio
async def test_mock_analyzer_is_deterministic(db_pool):
    """Same visitId always produces the same risk/pallor."""
    from ia_service.db.clinical_read_repo import VisitInferenceData

    _, visit_id = await _seed_visit(db_pool)
    visit_data = VisitInferenceData(
        visit_id=uuid.UUID(visit_id),
        weight_kg=10.0, height_cm=75.0,
        birth_date=date.today() - timedelta(days=400),
        sex="M", storage_path=None, image_id=None,
    )

    analyzer = MockAnalyzer()
    r1 = await analyzer.analyze(visit_data)
    r2 = await analyzer.analyze(visit_data)

    assert r1.risk_level   == r2.risk_level
    assert r1.pallor_level == r2.pallor_level
