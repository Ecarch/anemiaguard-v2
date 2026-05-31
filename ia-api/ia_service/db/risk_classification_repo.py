"""
UPSERT ia.risk_classifications.
Column names from V003__ia_results.sql:
  visit_id (UNIQUE NOT NULL), risk_level CHECK('bajo','moderado','alto'),
  determinant_factors (JSONB DEFAULT '[]'), justification_text,
  normative_fragments (JSONB DEFAULT '[]'), recommended_action, model_version, classified_at
"""
import json
import asyncpg
from ia_service.analyzers.base import AnalysisResult


async def save(
    pool: asyncpg.Pool,
    visit_id: str,
    result: AnalysisResult,
) -> str:
    """
    UPSERT into ia.risk_classifications by visit_id.
    risk_level must be lowercase to satisfy the DB CHECK constraint.
    Returns the row id (str).
    """
    async with pool.acquire() as conn:
        row = await conn.fetchrow(
            """
            INSERT INTO ia.risk_classifications
                (visit_id, risk_level, determinant_factors, justification_text,
                 normative_fragments, recommended_action, model_version)
            VALUES ($1::uuid, $2, $3::jsonb, $4, $5::jsonb, $6, $7)
            ON CONFLICT (visit_id) DO UPDATE SET
                risk_level          = EXCLUDED.risk_level,
                determinant_factors = EXCLUDED.determinant_factors,
                justification_text  = EXCLUDED.justification_text,
                recommended_action  = EXCLUDED.recommended_action,
                model_version       = EXCLUDED.model_version,
                classified_at       = NOW()
            RETURNING id::text
            """,
            visit_id,
            result.risk_level.lower(),   # DB CHECK: 'bajo'|'moderado'|'alto' (lowercase)
            json.dumps(result.determinant_factors),
            result.justification_text,
            json.dumps(result.normative_fragments or []),   # NTS-CRED fragments from RAG pipeline
            result.recommended_action,
            result.model_version,
        )
        return row["id"]
