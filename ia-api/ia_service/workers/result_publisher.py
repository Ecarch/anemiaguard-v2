"""
Publishes AnalysisResult to Redis Stream ia.results for Java's IaResultConsumer.
Fields expected by Java (IaRecordProcessor.processRecord):
  visitId     — UUID string
  riskLevel   — 'bajo' | 'moderado' | 'alto'  (Java does .toUpperCase() before valueOf)
  pallorLevel — 'normal' | 'leve' | 'moderado' | 'severo'
"""
from __future__ import annotations

import logging

import redis.asyncio as aioredis

from ia_service.analyzers.base import AnalysisResult
from ia_service.config import settings

logger = logging.getLogger(__name__)


async def publish(
    redis_client: aioredis.Redis,
    visit_id: str,
    result: AnalysisResult,
) -> None:
    """XADD ia.results with the analysis outcome."""
    await redis_client.xadd(
        settings.results_stream,
        {
            "visitId":     visit_id,
            "riskLevel":   result.risk_level,     # lowercase; Java applies toUpperCase()
            "pallorLevel": result.pallor_level,
        },
    )
    logger.info(
        "Publicado ia.results visitId=%s risk=%s pallor=%s",
        visit_id, result.risk_level, result.pallor_level,
    )
