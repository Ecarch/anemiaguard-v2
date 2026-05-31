from fastapi import APIRouter

router = APIRouter(tags=["Health"])

@router.get("/ia/health")
async def health():
    """Public health check — no X-Internal-Key required."""
    return {"status": "ok", "service": "ia-api"}
