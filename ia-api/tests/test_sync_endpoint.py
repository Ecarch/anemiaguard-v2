import pytest
from unittest.mock import patch, MagicMock
from fastapi.testclient import TestClient
from fastapi import FastAPI

from ia_service.api.router_imagen import router
from ia_service.api.dependencies import verify_internal_key


# Override the X-Internal-Key dependency for tests
async def override_key():
    pass  # No-op: skip key check in tests


app = FastAPI()
app.dependency_overrides[verify_internal_key] = override_key
app.include_router(router)


@pytest.fixture
def client():
    with TestClient(app) as c:
        yield c


def test_validar_imagen_archivo_no_encontrado(client):
    """Returns valid=False with failed_reasons when file not found."""
    response = client.post(
        "/ia/imagen/validar",
        json={
            "visit_id": "550e8400-e29b-41d4-a716-446655440000",
            "storage_path": "/no/existe.jpg",
        },
        headers={"X-Internal-Key": "test-key"},
    )
    assert response.status_code == 200
    data = response.json()
    assert data["valid"] is False
    assert data["score"] == 0.0
    assert len(data["failed_reasons"]) > 0


def test_validar_imagen_imagen_real(client, tmp_path):
    """Returns valid=True/False for a real JPEG written to temp dir."""
    from PIL import Image

    # Create a bright, clear test image
    img = Image.new("RGB", (300, 300), color=(120, 80, 80))  # reddish (conjunctiva-like)
    img_path = tmp_path / "test_eye.jpg"
    img.save(str(img_path), format="JPEG")

    response = client.post(
        "/ia/imagen/validar",
        json={
            "visit_id": "550e8400-e29b-41d4-a716-446655440001",
            "storage_path": str(img_path),
        },
        headers={"X-Internal-Key": "test-key"},
    )
    assert response.status_code == 200
    data = response.json()
    assert isinstance(data["valid"], bool)
    assert 0.0 <= data["score"] <= 1.0
    assert isinstance(data["failed_reasons"], list)


def test_validar_imagen_requiere_internal_key():
    """Without dependency override, missing key returns 422 (Header required)."""
    app_real = FastAPI()
    app_real.include_router(router)
    with TestClient(app_real, raise_server_exceptions=False) as c:
        response = c.post(
            "/ia/imagen/validar",
            json={"visit_id": "abc", "storage_path": "/x.jpg"},
            # No X-Internal-Key header
        )
    assert response.status_code == 422  # Unprocessable — missing required header
