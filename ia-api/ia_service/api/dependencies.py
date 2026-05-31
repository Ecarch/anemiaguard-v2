import hmac
from fastapi import Header, HTTPException, status
from ia_service.config import settings

async def verify_internal_key(x_internal_key: str = Header(...)):
    """
    Validates X-Internal-Key using constant-time comparison to prevent timing attacks.
    Returns 401 (not 403) so clients know authentication is required.
    """
    if not hmac.compare_digest(x_internal_key, settings.internal_key):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid or missing internal key",
        )
