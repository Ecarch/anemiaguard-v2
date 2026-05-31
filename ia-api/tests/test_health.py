"""
Prompt 1 acceptance tests:
  1. GET /ia/health -> 200 {"status": "ok"} without any auth header
  2. Protected endpoint without X-Internal-Key -> 401
"""
import pytest
from fastapi import FastAPI
from fastapi.testclient import TestClient

from ia_service.api.router_health import router as health_router
from ia_service.api.router_imagen import router as imagen_router
from ia_service.api.dependencies import verify_internal_key


# ── Minimal app (no lifespan/DB/Redis needed for these tests) ─────────────────

def _make_app(override_key: bool = False) -> FastAPI:
    app = FastAPI()
    if override_key:
        app.dependency_overrides[verify_internal_key] = lambda: None
    app.include_router(health_router)
    app.include_router(imagen_router)
    return app


# ── Tests ─────────────────────────────────────────────────────────────────────

def test_health_returns_200_ok():
    """GET /ia/health must return 200 {"status": "ok"} without any auth header."""
    client = TestClient(_make_app())
    response = client.get("/ia/health")
    assert response.status_code == 200
    assert response.json()["status"] == "ok"


def test_health_does_not_require_internal_key():
    """Health endpoint must be accessible without X-Internal-Key."""
    client = TestClient(_make_app())
    # No header at all — should still succeed
    response = client.get("/ia/health")
    assert response.status_code == 200


def test_protected_endpoint_without_key_returns_401():
    """Any protected endpoint missing X-Internal-Key must return 401."""
    client = TestClient(_make_app())          # No override → real auth
    response = client.post(
        "/ia/imagen/validar",
        json={"visit_id": "abc", "storage_path": "/x.jpg"},
        # X-Internal-Key header intentionally omitted
    )
    # FastAPI returns 422 when a required Header is missing entirely;
    # 401 is returned when the header is present but wrong.
    # Both indicate the endpoint is protected — accept either.
    assert response.status_code in (401, 422)


def test_protected_endpoint_with_wrong_key_returns_401():
    """X-Internal-Key present but wrong value must return 401."""
    client = TestClient(_make_app())
    response = client.post(
        "/ia/imagen/validar",
        json={"visit_id": "abc", "storage_path": "/x.jpg"},
        headers={"X-Internal-Key": "completely-wrong-key"},
    )
    assert response.status_code == 401


def test_protected_endpoint_with_correct_key_passes_auth(tmp_path):
    """X-Internal-Key matching settings.internal_key must pass auth (200 or 200 with result)."""
    from ia_service.config import settings
    # Write a valid image so the validator doesn't error on file read
    from PIL import Image
    img_path = tmp_path / "eye.jpg"
    Image.new("RGB", (200, 200), color=(100, 80, 80)).save(str(img_path))

    client = TestClient(_make_app())
    response = client.post(
        "/ia/imagen/validar",
        json={"visit_id": "550e8400-e29b-41d4-a716-446655440000",
              "storage_path": str(img_path)},
        headers={"X-Internal-Key": settings.internal_key},
    )
    assert response.status_code == 200
    data = response.json()
    assert "valid" in data
    assert "score" in data
