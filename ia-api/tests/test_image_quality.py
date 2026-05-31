"""
Prompt 2 acceptance tests — image quality validator.
Uses synthetic PIL images (no real eye images required).
"""
import io
import pytest
from PIL import Image

from ia_service.image_quality.validator import ImageQualityValidator
from ia_service.image_quality import brightness, sharpness


# ── Helpers ───────────────────────────────────────────────────────────────────

def make_jpeg(color: tuple, size: tuple = (200, 200)) -> bytes:
    img = Image.new("RGB", size, color=color)
    buf = io.BytesIO()
    img.save(buf, format="JPEG")
    return buf.getvalue()


# ── brightness module ─────────────────────────────────────────────────────────

def test_brightness_black_image_is_zero():
    img = Image.new("RGB", (100, 100), color=(0, 0, 0))
    assert brightness.score(img) == pytest.approx(0.0, abs=0.01)


def test_brightness_white_image_is_one():
    img = Image.new("RGB", (100, 100), color=(255, 255, 255))
    assert brightness.score(img) == pytest.approx(1.0, abs=0.01)


def test_brightness_mid_gray_is_half():
    img = Image.new("RGB", (100, 100), color=(127, 127, 127))
    s = brightness.score(img)
    assert 0.45 < s < 0.55


# ── sharpness module ──────────────────────────────────────────────────────────

def test_sharpness_flat_image_is_near_zero():
    """Uniform color image has no edges → Laplacian variance ≈ 0."""
    img = Image.new("RGB", (100, 100), color=(128, 128, 128))
    s = sharpness.score(img)
    assert s < 0.05


# ── ImageQualityValidator ─────────────────────────────────────────────────────

def test_black_image_fails_with_oscura():
    """Pure black image → brightness < 0.2 → 'imagen muy oscura'."""
    validator = ImageQualityValidator()
    result = validator.validate(make_jpeg((0, 0, 0)))

    assert result.valid is False
    assert "imagen muy oscura" in result.failed_reasons


def test_bright_image_has_no_darkness_reason():
    """Well-lit image should NOT have 'muy oscura' in failed_reasons."""
    validator = ImageQualityValidator()
    result = validator.validate(make_jpeg((200, 150, 150)))

    assert "imagen muy oscura" not in result.failed_reasons


def test_invalid_bytes_returns_false():
    """Non-image bytes → valid=False, score=0.0."""
    validator = ImageQualityValidator()
    result = validator.validate(b"not-an-image-at-all")

    assert result.valid is False
    assert result.score == 0.0


def test_score_has_three_decimal_precision():
    """score must be rounded to 3 decimal places."""
    validator = ImageQualityValidator()
    result = validator.validate(make_jpeg((100, 100, 100)))

    score_str = f"{result.score:.10f}".rstrip("0")
    decimal_part = score_str.split(".")[-1] if "." in score_str else ""
    assert len(decimal_part) <= 3


def test_valid_flag_requires_eye():
    """valid=True requires has_eye=True — synthetic images won't have eyes."""
    validator = ImageQualityValidator()
    result = validator.validate(make_jpeg((150, 100, 100)))

    if "ojo no detectado" in result.failed_reasons:
        assert result.valid is False


def test_overall_formula_white_flat():
    """
    White flat image: brightness≈1, sharpness≈0, has_eye=False.
    overall = 1*0.3 + 0*0.4 + 0*0.3 = 0.3 → valid=False.
    """
    validator = ImageQualityValidator()
    result = validator.validate(make_jpeg((255, 255, 255)))

    assert result.score <= 0.45
    assert result.valid is False


# ── StorageReader + endpoint integration ─────────────────────────────────────

def test_endpoint_missing_file_returns_valid_false_not_500(tmp_path):
    """storage_path does not exist → valid=False, 'imagen no encontrada', NOT 500."""
    from fastapi.testclient import TestClient
    from fastapi import FastAPI
    from ia_service.api.router_imagen import router
    from ia_service.api.dependencies import verify_internal_key

    app = FastAPI()
    app.dependency_overrides[verify_internal_key] = lambda: None
    app.include_router(router)

    with TestClient(app) as client:
        response = client.post(
            "/ia/imagen/validar",
            json={
                "visit_id": "550e8400-e29b-41d4-a716-446655440000",
                "storage_path": str(tmp_path / "does_not_exist.jpg"),
            },
        )

    assert response.status_code == 200          # never 500
    data = response.json()
    assert data["valid"] is False
    assert "imagen no encontrada" in data["failed_reasons"]


def test_endpoint_requires_internal_key():
    """Without X-Internal-Key header → 401 or 422 (endpoint is protected)."""
    from fastapi.testclient import TestClient
    from fastapi import FastAPI
    from ia_service.api.router_imagen import router

    app = FastAPI()
    app.include_router(router)

    with TestClient(app, raise_server_exceptions=False) as client:
        response = client.post(
            "/ia/imagen/validar",
            json={"visit_id": "550e8400-e29b-41d4-a716-446655440000",
                  "storage_path": "/x.jpg"},
        )

    assert response.status_code in (401, 422)


def test_endpoint_real_jpeg(tmp_path):
    """Existing JPEG → 200, score in [0,1], no 500."""
    from fastapi.testclient import TestClient
    from fastapi import FastAPI
    from ia_service.api.router_imagen import router
    from ia_service.api.dependencies import verify_internal_key

    img_path = tmp_path / "eye.jpg"
    Image.new("RGB", (300, 300), color=(120, 80, 80)).save(str(img_path))

    app = FastAPI()
    app.dependency_overrides[verify_internal_key] = lambda: None
    app.include_router(router)

    with TestClient(app) as client:
        response = client.post(
            "/ia/imagen/validar",
            json={"visit_id": "550e8400-e29b-41d4-a716-446655440001",
                  "storage_path": str(img_path)},
        )

    assert response.status_code == 200
    data = response.json()
    assert 0.0 <= data["score"] <= 1.0
    assert isinstance(data["valid"], bool)
    assert isinstance(data["failed_reasons"], list)
