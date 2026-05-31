from fastapi import APIRouter, Depends

from ia_service.api.dependencies import verify_internal_key
from ia_service.etl.schemas import EtlNormalizarRequest, EtlNormalizarResponse
from ia_service.etl.normalizer import normalize

router = APIRouter(prefix="/ia", tags=["ETL"])


@router.post(
    "/etl/normalizar",
    response_model=EtlNormalizarResponse,
    dependencies=[Depends(verify_internal_key)],
)
async def normalizar(request: EtlNormalizarRequest) -> EtlNormalizarResponse:
    """
    Validates and normalizes clinical data against NTS-CRED rules.
    Sync endpoint called by Java (<500ms). No model inference.
    Returns normalized values + IMC status.
    """
    return normalize(request)
