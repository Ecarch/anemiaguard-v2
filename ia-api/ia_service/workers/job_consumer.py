"""
Redis Streams worker — Prompt 4.
XREADGROUP ia.jobs → fetch clinical data → analyze → write ia.* → publish ia.results → XACK.
On failure: no XACK (message stays pending); DLQ handler checks delivery count.
"""
from __future__ import annotations

import asyncio
import logging

import redis.asyncio as aioredis

from ia_service.config import settings
from ia_service.analyzers.base import BaseAnalyzer
from ia_service.db.connection import get_pool
from ia_service.db import clinical_read_repo, vision_assessment_repo, risk_classification_repo
from ia_service.workers import result_publisher

logger = logging.getLogger(__name__)


async def process_job(
    redis_client: aioredis.Redis,
    analyzer: BaseAnalyzer,
    msg_id: bytes,
    fields: dict,
) -> None:
    """Process a single ia.jobs message end-to-end."""
    visit_id = fields.get(b"visitId", b"").decode()

    if not visit_id:
        logger.warning("Job %s sin visitId — descartando", msg_id)
        await redis_client.xack(settings.jobs_stream, settings.consumer_group, msg_id)
        return

    logger.info("Procesando job visitId=%s", visit_id)
    pool = await get_pool()

    try:
        # ── Step 1: Enrich from clinical.* (SELECT only) ─────────────────────
        visit_data = await clinical_read_repo.fetch_visit_for_inference(pool, visit_id)

        if visit_data is None:
            # Visit no longer exists — move to DLQ and ACK so it stops retrying
            logger.warning("visitId=%s no encontrado — moviendo a DLQ", visit_id)
            await redis_client.xadd(settings.dlq_stream, {
                "visitId": visit_id,
                "reason":  "visit not found in clinical.visits",
            })
            await redis_client.xack(settings.jobs_stream, settings.consumer_group, msg_id)
            return

        # ── Step 2: Inference ────────────────────────────────────────────────
        result = await analyzer.analyze(visit_data)

        # ── Step 3: Persist to ia.* ──────────────────────────────────────────
        await vision_assessment_repo.save(pool, visit_id, visit_data.image_id, result)
        await risk_classification_repo.save(pool, visit_id, result)

        # ── Step 4: Publish result for Java ──────────────────────────────────
        await result_publisher.publish(redis_client, visit_id, result)

        # ── Step 5: ACK (only on full success) ───────────────────────────────
        await redis_client.xack(settings.jobs_stream, settings.consumer_group, msg_id)
        logger.info("Job completado visitId=%s risk=%s", visit_id, result.risk_level)

    except Exception as exc:
        logger.error("Error en job visitId=%s: %s", visit_id, exc, exc_info=True)
        # No XACK → message stays pending; DLQ handler will move it after MAX_RETRIES
        from ia_service.workers.dlq_handler import check_and_move_to_dlq
        await check_and_move_to_dlq(redis_client, pool, msg_id, visit_id)


async def start_worker(analyzer: BaseAnalyzer) -> None:
    """
    Main consumer loop. Runs until asyncio.CancelledError (graceful shutdown from lifespan).
    Creates the consumer group with MKSTREAM on first run (captures BUSYGROUP on restart).
    """
    redis_client = aioredis.from_url(settings.redis_url, decode_responses=False)

    # XGROUP CREATE — idempotent via BUSYGROUP exception catch
    try:
        await redis_client.xgroup_create(
            settings.jobs_stream,
            settings.consumer_group,
            id="$",
            mkstream=True,
        )
        logger.info("Consumer group '%s' creado en '%s'",
                    settings.consumer_group, settings.jobs_stream)
    except Exception as exc:
        if "BUSYGROUP" in str(exc):
            logger.debug("Consumer group '%s' ya existe", settings.consumer_group)
        else:
            logger.warning("xgroup_create: %s", exc)

    logger.info("Worker '%s' escuchando '%s' (blocking 5s)",
                settings.consumer_name, settings.jobs_stream)

    while True:
        try:
            messages = await redis_client.xreadgroup(
                settings.consumer_group,
                settings.consumer_name,
                {settings.jobs_stream: ">"},
                count=5,
                block=5000,   # 5s blocking read — yields the event loop while idle
            )
            if messages:
                for _stream, msgs in messages:
                    for msg_id, fields in msgs:
                        await process_job(redis_client, analyzer, msg_id, fields)

        except asyncio.CancelledError:
            logger.info("Worker cancellado — cerrando")
            break
        except Exception as exc:
            logger.error("Error en worker loop: %s", exc, exc_info=True)
            await asyncio.sleep(2)

    await redis_client.aclose()
    logger.info("Worker detenido")
