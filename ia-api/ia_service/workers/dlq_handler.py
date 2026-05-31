import logging
from ia_service.config import settings

logger = logging.getLogger(__name__)

MAX_RETRIES = 3
DLQ_STREAM = "ia.dlq"


async def check_and_move_to_dlq(redis_client, pool, msg_id: bytes, visit_id: str):
    """
    Called when process_job fails. Checks pending count for this message.
    If delivery_count >= MAX_RETRIES, moves to DLQ and marks visit as ERROR_IA.
    """
    try:
        # Get pending info for this specific message
        pending_info = await redis_client.xpending_range(
            settings.jobs_stream,
            settings.consumer_group,
            min=msg_id,
            max=msg_id,
            count=1,
        )
        if not pending_info:
            return

        delivery_count = pending_info[0].get("times_delivered", 0)

        if delivery_count >= MAX_RETRIES:
            logger.warning(
                f"Job {visit_id} alcanzó {MAX_RETRIES} reintentos — moviendo a DLQ"
            )
            # Publish to DLQ
            await redis_client.xadd(DLQ_STREAM, {
                "visitId":      visit_id,
                "reason":       f"Falló {MAX_RETRIES} veces",
                "original_id":  msg_id.decode() if isinstance(msg_id, bytes) else msg_id,
            })
            # Mark visit as ERROR_IA in database
            await _mark_visit_error(pool, visit_id)
            # ACK the job so it's removed from pending (it's now in DLQ)
            await redis_client.xack(settings.jobs_stream, settings.consumer_group, msg_id)
            logger.warning(f"Job {visit_id} movido a '{DLQ_STREAM}'")

    except Exception as e:
        logger.error(f"Error en DLQ handler para {visit_id}: {e}", exc_info=True)


async def _mark_visit_error(pool, visit_id: str):
    """Marks clinical.visits.status = 'ERROR_IA'. Python has SELECT only on clinical — skip."""
    # NOTE: python_ia user has SELECT on clinical, not UPDATE.
    # Java's IaResultConsumer will detect the message in ia.dlq and update the status.
    # Python logs the event; Java handles the clinical.visits update.
    logger.info(
        f"Visit {visit_id} en DLQ — Java's IaResultConsumer debe actualizar status=ERROR_IA"
    )
