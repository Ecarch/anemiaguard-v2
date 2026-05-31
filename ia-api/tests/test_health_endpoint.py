import pytest
from fastapi.testclient import TestClient


def test_health_returns_ok():
    """GET /ia/health returns 200 with status ok."""
    # Import app without starting lifespan (TestClient handles it)
    from ia_service.api.router_health import router
    from fastapi import FastAPI

    app = FastAPI()
    app.include_router(router)

    with TestClient(app) as client:
        response = client.get("/ia/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "ok"
    assert data["service"] == "ia-api"
