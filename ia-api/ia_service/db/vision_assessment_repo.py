"""
UPSERT ia.vision_assessments.
Column names from V003__ia_results.sql:
  visit_id (UNIQUE NOT NULL), image_id (NOT NULL), pallor_level, pallor_score,
  confidence_score, description, model_version, assessed_at
"""
import asyncpg
from ia_service.analyzers.base import AnalysisResult


async def save(
    pool: asyncpg.Pool,
    visit_id: str,
    image_id: str | None,
    result: AnalysisResult,
) -> str | None:
    """
    UPSERT into ia.vision_assessments by visit_id.
    Returns the row id (str) or None if skipped because image_id is NULL
    (the column is NOT NULL in the schema — we skip rather than violate).
    """
    if image_id is None:
        return None

    async with pool.acquire() as conn:
        row = await conn.fetchrow(
            """
            INSERT INTO ia.vision_assessments
                (visit_id, image_id, pallor_level, pallor_score,
                 confidence_score, description, model_version)
            VALUES ($1::uuid, $2::uuid, $3, $4, $5, $6, $7)
            ON CONFLICT (visit_id) DO UPDATE SET
                pallor_level     = EXCLUDED.pallor_level,
                pallor_score     = EXCLUDED.pallor_score,
                confidence_score = EXCLUDED.confidence_score,
                description      = EXCLUDED.description,
                model_version    = EXCLUDED.model_version,
                assessed_at      = NOW()
            RETURNING id::text
            """,
            visit_id,
            image_id,
            result.pallor_level,       # 'normal' | 'leve' | 'moderado' | 'severo'
            result.pallor_score,
            result.confidence_score,   # actual model confidence (0.0 = low confidence / needs review)
            result.justification_text,
            result.model_version,
        )
        return row["id"]
