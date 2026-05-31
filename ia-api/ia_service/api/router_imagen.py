from uuid import UUID
from fastapi import APIRouter, Depends
from pydantic import BaseModel

from ia_service.api.dependencies import verify_internal_key
from ia_service.image_quality.validator import ImageQualityValidator
from ia_service.image_quality.storage_reader import StorageReader


# ── Schemas ───────────────────────────────────────────────────────────────────

class ImagenValidarRequest(BaseModel):
    visit_id: UUID
    storage_path: str

class ImagenValidarResponse(BaseModel):
    valid: bool
    score: float
    failed_reasons: list[str]


# ── Singletons ────────────────────────────────────────────────────────────────

_validator = ImageQualityValidator()
_storage   = StorageReader()

# ── Router ────────────────────────────────────────────────────────────────────

router = APIRouter(prefix="/ia", tags=["IA"])


@router.post(
    "/imagen/validar",
    response_model=ImagenValidarResponse,
    dependencies=[Depends(verify_internal_key)],
)
async def validar_imagen(request: ImagenValidarRequest) -> ImagenValidarResponse:
    """
    Sync endpoint called by Java (<2s).
    Validates image quality only — does NOT load any AI model.
    """
    image_bytes = _storage.read(request.storage_path)

    if image_bytes is None:
        return ImagenValidarResponse(
            valid=False,
            score=0.0,
            failed_reasons=["imagen no encontrada"],
        )

    result = _validator.validate(image_bytes)
    return ImagenValidarResponse(
        valid=result.valid,
        score=result.score,
        failed_reasons=result.failed_reasons,
    )
