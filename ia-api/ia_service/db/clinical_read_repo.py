"""
READ-ONLY queries on clinical.* schema.
python_ia user has SELECT on clinical, but no INSERT/UPDATE/DELETE.
Column names verified against V002__clinical_schema.sql and V003__ia_results.sql.
"""
from __future__ import annotations

import asyncpg
from dataclasses import dataclass
from datetime import date
from typing import Optional
from uuid import UUID


@dataclass
class VisitInferenceData:
    """All data needed by the analyzer to produce a risk classification."""
    visit_id: UUID
    weight_kg: Optional[float]
    height_cm: Optional[float]
    birth_date: Optional[date]
    sex: Optional[str]           # 'M' | 'F'
    storage_path: Optional[str]  # path of most-recent conjunctiva image, or None
    image_id: Optional[str]      # UUID string of ia.conjunctiva_images row, or None


async def fetch_visit_for_inference(
    pool: asyncpg.Pool,
    visit_id: str,
) -> Optional[VisitInferenceData]:
    """
    JOIN clinical.visits + clinical.children + (optional) ia.conjunctiva_images.
    Returns None if visit_id does not exist.

    Table/column names from:
      V002__clinical_schema.sql  →  clinical.visits, clinical.children
      V003__ia_results.sql       →  ia.conjunctiva_images
    """
    async with pool.acquire() as conn:
        row = await conn.fetchrow(
            """
            SELECT
                v.id                          AS visit_id,
                v.weight_kg,
                v.height_cm,
                c.birth_date,
                c.sex,
                img.storage_path,
                img.id::text                  AS image_id
            FROM clinical.visits v
            JOIN clinical.children c
                ON c.id = v.child_id
            LEFT JOIN LATERAL (
                SELECT id, storage_path
                FROM ia.conjunctiva_images
                WHERE visit_id = v.id
                ORDER BY uploaded_at DESC
                LIMIT 1
            ) img ON TRUE
            WHERE v.id = $1::uuid
            """,
            visit_id,
        )

    if row is None:
        return None

    return VisitInferenceData(
        visit_id=row["visit_id"],
        weight_kg=float(row["weight_kg"]) if row["weight_kg"] is not None else None,
        height_cm=float(row["height_cm"]) if row["height_cm"] is not None else None,
        birth_date=row["birth_date"],
        sex=row["sex"],
        storage_path=row["storage_path"],
        image_id=row["image_id"],
    )
