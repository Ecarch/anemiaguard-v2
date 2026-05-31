import asyncio, logging, json
from contextlib import asynccontextmanager
from fastapi import FastAPI

from ia_service.config import settings
from ia_service.api.router_imagen import router as imagen_router
from ia_service.api.router_health import router as health_router
from ia_service.api.router_etl import router as etl_router
from ia_service.middleware.request_id import RequestIdMiddleware
from ia_service.db.connection import close_pool

# ── Structured JSON logging ───────────────────────────────────────────────────

class JsonFormatter(logging.Formatter):
    """Emits each log record as a single JSON line for Loki/Promtail consumption."""

    def format(self, record: logging.LogRecord) -> str:
        from ia_service.middleware.request_id import get_request_id
        payload = {
            "ts":         self.formatTime(record, "%Y-%m-%dT%H:%M:%S"),
            "level":      record.levelname,
            "logger":     record.name,
            "msg":        record.getMessage(),
            "request_id": get_request_id(),
        }
        if record.exc_info:
            payload["exc"] = self.formatException(record.exc_info)
        return json.dumps(payload, ensure_ascii=False)

def _configure_logging():
    handler = logging.StreamHandler()
    handler.setFormatter(JsonFormatter())
    root = logging.getLogger()
    root.handlers.clear()
    root.addHandler(handler)
    root.setLevel(getattr(logging, settings.log_level.upper(), logging.INFO))

_configure_logging()
logger = logging.getLogger(__name__)

# ── Lifespan ──────────────────────────────────────────────────────────────────

_worker_task: asyncio.Task | None = None

@asynccontextmanager
async def lifespan(app: FastAPI):
    global _worker_task

    # DB pool — eagerly opened so startup failure is loud
    from ia_service.db.connection import get_pool
    await get_pool()
    logger.info("asyncpg pool abierto")

    # Redis client — kept open for the worker
    import redis.asyncio as aioredis
    redis_client = aioredis.from_url(settings.redis_url, decode_responses=False)
    app.state.redis = redis_client
    logger.info("Redis client abierto")

    # Load analyzer
    if settings.ia_analyzer_mode == "real":
        from ia_service.analyzers.real_analyzer import RealAnalyzer
        analyzer = RealAnalyzer()
        logger.info("Modo REAL — RealAnalyzer (Qwen2.5-VL-7B) activo; cold-start en primer job")
    else:
        from ia_service.analyzers.mock_analyzer import MockAnalyzer
        analyzer = MockAnalyzer()
        logger.info("Modo MOCK activo (IA_ANALYZER_MODE=mock)")

    # Background worker
    from ia_service.workers.job_consumer import start_worker
    _worker_task = asyncio.create_task(start_worker(analyzer))
    logger.info("Worker Redis Streams iniciado")

    yield  # ── app running ──

    # Graceful shutdown
    if _worker_task and not _worker_task.done():
        _worker_task.cancel()
        try:
            await _worker_task
        except asyncio.CancelledError:
            pass

    await redis_client.aclose()
    await close_pool()
    logger.info("ia-api shutdown completo")

# ── App ───────────────────────────────────────────────────────────────────────

app = FastAPI(
    title="AnemiaGuard IA Service",
    description="Análisis de palidez conjuntival y clasificación de riesgo de anemia",
    version="0.1.0-mock",
    lifespan=lifespan,
    docs_url="/docs",
    openapi_url="/openapi.json",
)

app.add_middleware(RequestIdMiddleware)
app.include_router(health_router)
app.include_router(imagen_router)
app.include_router(etl_router)

if __name__ == "__main__":
    import uvicorn
    uvicorn.run("ia_service.main:app", host="0.0.0.0", port=settings.port, reload=False)
