"""
Prompt 3 acceptance tests — asyncpg DB layer.

Requires Docker running. Uses testcontainers-postgres to spin up a real
PostgreSQL 16 instance for each test session.

Tests:
  1. Pool opens and closes cleanly.
  2. UPSERT risk_classification is idempotent (same visit_id twice → 1 row).
  3. UPSERT vision_assessment is idempotent when image_id is provided.
  4. python_ia user cannot INSERT into clinical.* (InsufficientPrivilegeError).
  5. fetch_visit_for_inference returns None for unknown visit_id.
"""
from __future__ import annotations

import json
import uuid
from datetime import date, timedelta

import asyncpg
import pytest
import pytest_asyncio

from testcontainers.postgres import PostgresContainer

from ia_service.analyzers.base import AnalysisResult
from ia_service.db import risk_classification_repo, vision_assessment_repo
from ia_service.db.clinical_read_repo import fetch_visit_for_inference

# ── Test data ─────────────────────────────────────────────────────────────────

MOCK_RESULT = AnalysisResult(
    pallor_level="moderado",
    pallor_score=0.55,
    risk_level="moderado",
    determinant_factors=["factor_test"],
    justification_text="Test justification",
    recommended_action="Test action",
    model_version="test-v1",
)


# ── DB setup helpers ──────────────────────────────────────────────────────────

SETUP_SQL = """
-- Minimal schema matching V002 + V003 structure (no FK to auth.users for simplicity)
CREATE SCHEMA IF NOT EXISTS clinical;
CREATE SCHEMA IF NOT EXISTS ia;

-- clinical tables (simplified — no FK to auth.users)
CREATE TABLE IF NOT EXISTS clinical.children (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    first_name VARCHAR(100) NOT NULL,
    last_name  VARCHAR(100) NOT NULL,
    birth_date DATE NOT NULL,
    sex        CHAR(1) NOT NULL
);

CREATE TABLE IF NOT EXISTS clinical.visits (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    child_id    UUID NOT NULL REFERENCES clinical.children(id),
    promotor_id UUID NOT NULL,
    visit_date  DATE NOT NULL DEFAULT CURRENT_DATE,
    status      VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    weight_kg   DECIMAL(5,2),
    height_cm   DECIMAL(5,1)
);

-- ia tables (exact schema from V003)
CREATE TABLE IF NOT EXISTS ia.conjunctiva_images (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    visit_id      UUID NOT NULL REFERENCES clinical.visits(id),
    filename_hash VARCHAR(64) UNIQUE NOT NULL,
    storage_path  TEXT NOT NULL,
    uploaded_at   TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS ia.vision_assessments (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    visit_id         UUID UNIQUE NOT NULL REFERENCES clinical.visits(id),
    image_id         UUID NOT NULL REFERENCES ia.conjunctiva_images(id),
    pallor_level     VARCHAR(20) NOT NULL,
    pallor_score     DECIMAL(4,3),
    confidence_score DECIMAL(4,3),
    description      TEXT,
    model_version    VARCHAR(50),
    assessed_at      TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS ia.risk_classifications (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    visit_id            UUID UNIQUE NOT NULL REFERENCES clinical.visits(id),
    risk_level          VARCHAR(20) NOT NULL,
    determinant_factors JSONB NOT NULL DEFAULT '[]',
    justification_text  TEXT,
    normative_fragments JSONB NOT NULL DEFAULT '[]',
    recommended_action  TEXT,
    model_version       VARCHAR(50),
    classified_at       TIMESTAMPTZ DEFAULT NOW()
);

-- python_ia user (read-only on clinical, owner of ia)
CREATE USER python_ia_test WITH PASSWORD 'test_pass';
GRANT USAGE ON SCHEMA clinical TO python_ia_test;
GRANT SELECT ON ALL TABLES IN SCHEMA clinical TO python_ia_test;
GRANT USAGE, CREATE ON SCHEMA ia TO python_ia_test;
GRANT ALL ON ALL TABLES IN SCHEMA ia TO python_ia_test;
GRANT ALL ON ALL SEQUENCES IN SCHEMA ia TO python_ia_test;
"""


async def _seed_visit(pool: asyncpg.Pool) -> tuple[str, str]:
    """Insert a child + visit row. Returns (child_id, visit_id)."""
    async with pool.acquire() as conn:
        child_id = await conn.fetchval(
            """INSERT INTO clinical.children (first_name, last_name, birth_date, sex)
               VALUES ('Test', 'Nino', $1, 'M') RETURNING id::text""",
            date.today() - timedelta(days=400),
        )
        visit_id = await conn.fetchval(
            """INSERT INTO clinical.visits (child_id, promotor_id, weight_kg, height_cm)
               VALUES ($1::uuid, $2::uuid, 10.5, 78.0) RETURNING id::text""",
            child_id,
            str(uuid.uuid4()),
        )
    return child_id, visit_id


async def _seed_image(pool: asyncpg.Pool, visit_id: str) -> str:
    """Insert a conjunctiva_images row. Returns image_id."""
    async with pool.acquire() as conn:
        image_id = await conn.fetchval(
            """INSERT INTO ia.conjunctiva_images (visit_id, filename_hash, storage_path)
               VALUES ($1::uuid, $2, '/test/img.jpg') RETURNING id::text""",
            visit_id,
            uuid.uuid4().hex,
        )
    return image_id


# ── Fixtures ──────────────────────────────────────────────────────────────────

@pytest.fixture(scope="session")
def pg_dsn():
    """Session-scoped Postgres container. Returns superuser DSN."""
    with PostgresContainer("postgres:16-alpine") as pg:
        dsn = pg.get_connection_url().replace("psycopg2", "asyncpg")
        # testcontainers returns postgresql+asyncpg:// — asyncpg wants postgresql://
        dsn = dsn.replace("postgresql+asyncpg", "postgresql")
        yield dsn


@pytest_asyncio.fixture(scope="session")
async def admin_pool(pg_dsn):
    """asyncpg pool connected as superuser (postgres). Creates schema + users."""
    pool = await asyncpg.create_pool(pg_dsn, min_size=1, max_size=3)
    async with pool.acquire() as conn:
        await conn.execute(SETUP_SQL)
    yield pool
    await pool.close()


@pytest_asyncio.fixture
async def pool(admin_pool):
    """Yields admin_pool — used as the 'superuser' pool for seeding data."""
    return admin_pool


@pytest_asyncio.fixture
async def python_ia_pool(pg_dsn):
    """asyncpg pool connected as python_ia_test (restricted user)."""
    # Replace credentials in DSN
    restricted_dsn = pg_dsn.replace(
        pg_dsn.split("@")[0].split("://")[1],
        "python_ia_test:test_pass",
    )
    p = await asyncpg.create_pool(restricted_dsn, min_size=1, max_size=2)
    yield p
    await p.close()


# ── Tests ─────────────────────────────────────────────────────────────────────

@pytest.mark.asyncio
async def test_pool_opens_and_closes(pg_dsn):
    """Pool can be opened and closed without error."""
    p = await asyncpg.create_pool(pg_dsn, min_size=1, max_size=2)
    assert not p.is_closing()
    await p.close()
    assert p.is_closing()


@pytest.mark.asyncio
async def test_risk_classification_upsert_idempotent(pool):
    """Saving the same visit_id twice must not create duplicate rows."""
    _, visit_id = await _seed_visit(pool)

    await risk_classification_repo.save(pool, visit_id, MOCK_RESULT)
    await risk_classification_repo.save(pool, visit_id, MOCK_RESULT)  # second time

    async with pool.acquire() as conn:
        count = await conn.fetchval(
            "SELECT COUNT(*) FROM ia.risk_classifications WHERE visit_id = $1::uuid",
            visit_id,
        )
    assert count == 1, "UPSERT must not duplicate rows for the same visit_id"


@pytest.mark.asyncio
async def test_risk_classification_updates_on_conflict(pool):
    """Second save updates risk_level and classified_at."""
    _, visit_id = await _seed_visit(pool)

    result_bajo = AnalysisResult(
        pallor_level="normal", pallor_score=0.1, risk_level="bajo",
        determinant_factors=[], justification_text="first",
        recommended_action="action", model_version="v1",
    )
    result_alto = AnalysisResult(
        pallor_level="severo", pallor_score=0.9, risk_level="alto",
        determinant_factors=["f1"], justification_text="second",
        recommended_action="urgent", model_version="v2",
    )

    await risk_classification_repo.save(pool, visit_id, result_bajo)
    await risk_classification_repo.save(pool, visit_id, result_alto)

    async with pool.acquire() as conn:
        row = await conn.fetchrow(
            "SELECT risk_level FROM ia.risk_classifications WHERE visit_id = $1::uuid",
            visit_id,
        )
    assert row["risk_level"] == "alto"


@pytest.mark.asyncio
async def test_vision_assessment_upsert_idempotent(pool):
    """Saving the same visit_id + image_id twice must produce 1 row."""
    _, visit_id = await _seed_visit(pool)
    image_id = await _seed_image(pool, visit_id)

    await vision_assessment_repo.save(pool, visit_id, image_id, MOCK_RESULT)
    await vision_assessment_repo.save(pool, visit_id, image_id, MOCK_RESULT)

    async with pool.acquire() as conn:
        count = await conn.fetchval(
            "SELECT COUNT(*) FROM ia.vision_assessments WHERE visit_id = $1::uuid",
            visit_id,
        )
    assert count == 1


@pytest.mark.asyncio
async def test_vision_assessment_skipped_when_no_image(pool):
    """save() with image_id=None returns None and inserts nothing."""
    _, visit_id = await _seed_visit(pool)

    result = await vision_assessment_repo.save(pool, visit_id, None, MOCK_RESULT)
    assert result is None

    async with pool.acquire() as conn:
        count = await conn.fetchval(
            "SELECT COUNT(*) FROM ia.vision_assessments WHERE visit_id = $1::uuid",
            visit_id,
        )
    assert count == 0


@pytest.mark.asyncio
async def test_fetch_visit_returns_none_for_unknown(pool):
    """fetch_visit_for_inference returns None for a UUID that doesn't exist."""
    result = await fetch_visit_for_inference(pool, str(uuid.uuid4()))
    assert result is None


@pytest.mark.asyncio
async def test_fetch_visit_returns_data(pool):
    """fetch_visit_for_inference returns correct fields for a known visit."""
    _, visit_id = await _seed_visit(pool)

    data = await fetch_visit_for_inference(pool, visit_id)

    assert data is not None
    assert str(data.visit_id) == visit_id
    assert data.weight_kg == pytest.approx(10.5)
    assert data.height_cm == pytest.approx(78.0)
    assert data.birth_date is not None
    assert data.sex == "M"


@pytest.mark.asyncio
async def test_python_ia_cannot_insert_into_clinical(python_ia_pool):
    """
    python_ia user has SELECT-only on clinical.* — INSERT must raise InsufficientPrivilegeError.
    This mirrors the Postgres GRANT setup from V001__init_auth.sql.
    """
    with pytest.raises(asyncpg.exceptions.InsufficientPrivilegeError):
        async with python_ia_pool.acquire() as conn:
            await conn.execute(
                """INSERT INTO clinical.children (first_name, last_name, birth_date, sex)
                   VALUES ('Hack', 'Attempt', CURRENT_DATE - 400, 'M')"""
            )
