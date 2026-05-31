"""
ImageQualityValidator — orchestrates brightness, sharpness and eye detection.
Exact business rules from Prompt 2 of the Sprint 2A plan.
"""
import io
from dataclasses import dataclass, field
from typing import List

from PIL import Image

from ia_service.image_quality import brightness, sharpness, eye_detector


@dataclass
class ImageValidationResult:
    valid: bool
    score: float          # 3 decimal places
    failed_reasons: List[str] = field(default_factory=list)


def _strip_exif(image_bytes: bytes) -> Image.Image:
    """
    Opens the image and returns a clean PIL Image with EXIF removed.
    Correct approach: decode pixels, re-encode in-memory without metadata.
    (piexif.remove operates on bytes but can corrupt JPEG markers on some files.)
    """
    img = Image.open(io.BytesIO(image_bytes))
    # Force decode into memory so we have raw pixel data
    img.load()
    # Create a new image from the pixel data alone — no EXIF
    clean = Image.new(img.mode, img.size)
    clean.putdata(list(img.getdata()))
    return clean


class ImageQualityValidator:

    def validate(self, image_bytes: bytes) -> ImageValidationResult:
        failed: List[str] = []

        try:
            img = _strip_exif(image_bytes)
        except Exception as exc:
            return ImageValidationResult(
                valid=False, score=0.0,
                failed_reasons=[f"imagen no válida: {exc}"]
            )

        b_score = brightness.score(img)
        s_score = sharpness.score(img)
        eye_present = eye_detector.has_eye(img)

        # Business rules
        if b_score < 0.2:
            failed.append("imagen muy oscura")
        if s_score < 0.1:
            failed.append("imagen borrosa")
        if not eye_present:
            failed.append("ojo no detectado")

        overall = round(b_score * 0.3 + s_score * 0.4 + (1.0 if eye_present else 0.0) * 0.3, 3)
        valid = overall >= 0.5 and eye_present

        return ImageValidationResult(valid=valid, score=overall, failed_reasons=failed)
