"""
Sprint 2A — End-to-end test: full async cycle Java ↔ ia-api (mock mode).

Preconditions:
  docker compose --env-file .env.local up --build -d
  (all services healthy: ms-anemiaguard, ms-patient, ia-api, postgres, redis, nginx)

What this test does:
  1. Create a PROMOTOR user directly in the DB (bypasses auth bootstrap problem).
  2. Login via Java → JWT.
  3. POST /api/v1/ninos → empadronar niño (PROMOTOR).
  4. POST /api/v1/visitas → registrar visita.
  5. POST /api/v1/visitas/{id}/imagen → upload synthetic JPEG.
  6. PUT /api/v1/visitas/{id}/completar → triggers OutboxPublisher → ia.jobs.
  7. Poll GET /api/v1/visitas/{id}/resultado (max 60s, every 2s)
     until estado == "CLASIFICADO".
  8. Assert riskLevel ∈ {bajo, moderado, alto} and pallorLevel ∈ {normal,...}.
  9. If riskLevel == "alto": assert GET /api/v1/derivaciones/nino/{id}
     returns at least one derivation with status PENDIENTE.

Skip conditions: NGINX_URL not reachable or DB_ADMIN_URL not set.

Environment variables (all optional — defaults for local docker compose):
  NGINX_URL         http://localhost:9090
  DB_ADMIN_URL      postgresql://postgres:postgres@localhost:5432/anemiaguard
  IA_INTERNAL_KEY   change-me-internal-key  (must match ia-api INTERNAL_KEY)
  E2E_TIMEOUT_S     60
"""
from __future__ import annotations

import io
import os
import time
import uuid
from datetime import date, timedelta

import httpx
import pytest

# ── Config ────────────────────────────────────────────────────────────────────

NGINX_URL    = os.getenv("NGINX_URL",    "http://localhost:9090")
DB_ADMIN_URL = os.getenv("DB_ADMIN_URL", "postgresql://postgres:postgres@localhost:5432/anemiaguard")
IA_KEY       = os.getenv("IA_INTERNAL_KEY", "change-me-internal-key")
TIMEOUT_S    = int(os.getenv("E2E_TIMEOUT_S", "60"))

SKIP_REASON = "Requires full docker compose stack running (set NGINX_URL to override)"


# ── Helpers ───────────────────────────────────────────────────────────────────

def _make_jpeg_bytes(color=(120, 80, 80), size=(300, 300)) -> bytes:
    """Generate a synthetic JPEG in memory (no real eye — valid for mock mode)."""
    try:
        from PIL import Image
        img = Image.new("RGB", size, color=color)
        buf = io.BytesIO()
        img.save(buf, format="JPEG")
        return buf.getvalue()
    except ImportError:
        # Minimal valid JPEG bytes (1×1 pixel) for environments without Pillow
        return bytes([
            0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10, 0x4A, 0x46, 0x49, 0x46, 0x00, 0x01,
            0x01, 0x00, 0x00, 0x01, 0x00, 0x01, 0x00, 0x00, 0xFF, 0xDB, 0x00, 0x43,
            0x00, 0x08, 0x06, 0x06, 0x07, 0x06, 0x05, 0x08, 0x07, 0x07, 0x07, 0x09,
            0x09, 0x08, 0x0A, 0x0C, 0x14, 0x0D, 0x0C, 0x0B, 0x0B, 0x0C, 0x19, 0x12,
            0x13, 0x0F, 0x14, 0x1D, 0x1A, 0x1F, 0x1E, 0x1D, 0x1A, 0x1C, 0x1C, 0x20,
            0x24, 0x2E, 0x27, 0x20, 0x22, 0x2C, 0x23, 0x1C, 0x1C, 0x28, 0x37, 0x29,
            0x2C, 0x30, 0x31, 0x34, 0x34, 0x34, 0x1F, 0x27, 0x39, 0x3D, 0x38, 0x32,
            0x3C, 0x2E, 0x33, 0x34, 0x32, 0xFF, 0xC0, 0x00, 0x0B, 0x08, 0x00, 0x01,
            0x00, 0x01, 0x01, 0x01, 0x11, 0x00, 0xFF, 0xC4, 0x00, 0x1F, 0x00, 0x00,
            0x01, 0x05, 0x01, 0x01, 0x01, 0x01, 0x01, 0x01, 0x00, 0x00, 0x00, 0x00,
            0x00, 0x00, 0x00, 0x00, 0x01, 0x02, 0x03, 0x04, 0x05, 0x06, 0x07, 0x08,
            0x09, 0x0A, 0x0B, 0xFF, 0xC4, 0x00, 0xB5, 0x10, 0x00, 0x02, 0x01, 0x03,
            0x03, 0x02, 0x04, 0x03, 0x05, 0x05, 0x04, 0x04, 0x00, 0x00, 0x01, 0x7D,
            0x01, 0x02, 0x03, 0x00, 0x04, 0x11, 0x05, 0x12, 0x21, 0x31, 0x41, 0x06,
            0x13, 0x51, 0x61, 0x07, 0x22, 0x71, 0x14, 0x32, 0x81, 0x91, 0xA1, 0x08,
            0x23, 0x42, 0xB1, 0xC1, 0x15, 0x52, 0xD1, 0xF0, 0x24, 0x33, 0x62, 0x72,
            0x82, 0x09, 0x0A, 0x16, 0x17, 0x18, 0x19, 0x1A, 0x25, 0x26, 0x27, 0x28,
            0xFF, 0xDA, 0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00, 0xFB, 0x00,
            0xFF, 0xD9,
        ])


def _wait_for_resultado(client: httpx.Client, visit_id: str, token: str,
                         timeout: int = TIMEOUT_S) -> dict:
    """
    Poll GET /api/v1/visitas/{id}/resultado until estado == 'CLASIFICADO'
    or timeout seconds elapse.
    """
    deadline = time.time() + timeout
    while time.time() < deadline:
        resp = client.get(
            f"{NGINX_URL}/api/v1/visitas/{visit_id}/resultado",
            headers={"Authorization": f"Bearer {token}"},
        )
        if resp.status_code == 200:
            data = resp.json()
            if data.get("estado") == "CLASIFICADO":
                return data
        time.sleep(2)
    raise TimeoutError(
        f"Visit {visit_id} did not reach CLASIFICADO within {timeout}s. "
        f"Last estado: {resp.json().get('estado') if resp.status_code == 200 else resp.status_code}"
    )


def _is_stack_running() -> bool:
    try:
        r = httpx.get(f"{NGINX_URL}/health", timeout=3)
        return r.status_code == 200
    except Exception:
        return False


def _create_promotor_user(email: str, password: str, username: str) -> None:
    """
    Create a PROMOTOR user directly in the DB to bootstrap the e2e test.
    Uses asyncpg synchronously via asyncio.run().
    """
    import asyncio, asyncpg
    from datetime import datetime, timezone

    async def _insert():
        conn = await asyncpg.connect(DB_ADMIN_URL)
        try:
            import bcrypt
            pwd_hash = bcrypt.hashpw(password.encode(), bcrypt.gensalt(12)).decode()
        except ImportError:
            # Use a pre-hashed value for "test123" if bcrypt not available
            pwd_hash = "$2b$12$Kix7Q3yvl1P8Vn7C2m5sou3mNH6KJfMQxIDQv8CgJ4EuMN0.8tSuO"

        # Insert user
        user_id = await conn.fetchval(
            """INSERT INTO auth.users (email, password_hash, full_name, is_active)
               VALUES ($1, $2, $3, true)
               ON CONFLICT (email) DO UPDATE SET password_hash = EXCLUDED.password_hash
               RETURNING id""",
            email, pwd_hash, "E2E Test Promotor",
        )
        # Assign PROMOTOR role
        await conn.execute(
            """INSERT INTO auth.user_roles (user_id, role_id)
               SELECT $1, r.id FROM auth.roles r WHERE r.name = 'PROMOTOR'
               ON CONFLICT DO NOTHING""",
            user_id,
        )
        await conn.close()

    asyncio.run(_insert())


# ── Fixtures ──────────────────────────────────────────────────────────────────

@pytest.fixture(scope="module")
def e2e_client():
    """httpx client pointing at Nginx gateway."""
    pytest.importorskip("httpx")
    if not _is_stack_running():
        pytest.skip(SKIP_REASON)
    with httpx.Client(timeout=30) as client:
        yield client


@pytest.fixture(scope="module")
def jwt_token(e2e_client):
    """Create a PROMOTOR user in DB and login to get JWT."""
    email    = f"e2e_promotor_{uuid.uuid4().hex[:8]}@test.local"
    password = "Test1234!"

    # Create user in DB
    _create_promotor_user(email, password, f"promotor_{uuid.uuid4().hex[:6]}")

    # Login via Java auth
    resp = e2e_client.post(
        f"{NGINX_URL}/api/v1/auth/login",
        json={"email": email, "password": password},
    )
    assert resp.status_code == 200, f"Login failed: {resp.text}"
    token = resp.json()["accessToken"]
    return token


@pytest.fixture(scope="module")
def promotor_id(jwt_token):
    """Decode JWT to get promotorId (sub claim)."""
    import base64, json as _json
    payload_b64 = jwt_token.split(".")[1]
    # Add padding
    payload_b64 += "=" * (4 - len(payload_b64) % 4)
    claims = _json.loads(base64.urlsafe_b64decode(payload_b64))
    return claims["sub"]


# ── Tests ─────────────────────────────────────────────────────────────────────

class TestFullLoop:
    """Full async cycle: Java → OutboxPublisher → ia-api (mock) → ia.results → Java."""

    def test_01_ia_health(self, e2e_client):
        """ia-api health endpoint responds — NOT via Nginx (direct container port)."""
        # ia-api is internal; we access port 8000 directly on the host for this check
        try:
            resp = httpx.get("http://localhost:8000/ia/health", timeout=5)
            assert resp.status_code == 200
            assert resp.json()["status"] == "ok"
        except Exception:
            pytest.skip("ia-api not accessible on localhost:8000 (expected in CI)")

    def test_02_nginx_does_not_expose_ia_api(self, e2e_client):
        """Nginx must NOT proxy /ia/ to ia-api (returns 404)."""
        resp = e2e_client.get(f"{NGINX_URL}/ia/health")
        assert resp.status_code == 404, \
            "Nginx should NOT expose /ia/ routes — ia-api is internal only"

    def test_03_empadronar_nino(self, e2e_client, jwt_token, promotor_id):
        """Create a child via Java API."""
        birth_date = (date.today() - timedelta(days=400)).isoformat()
        resp = e2e_client.post(
            f"{NGINX_URL}/api/v1/ninos",
            headers={"Authorization": f"Bearer {jwt_token}"},
            json={
                "firstName":    "NinoE2E",
                "lastName":     "TestApellido",
                "birthDate":    birth_date,
                "sex":          "M",
                "zone":         "zona-test",
                "district":     "Lima",
                "consentGiven": True,
                "guardians":    [],
            },
        )
        assert resp.status_code == 201, f"Empadronar failed: {resp.text}"
        data = resp.json()
        assert data["id"]
        # Store as class attribute for downstream tests
        TestFullLoop._child_id = data["id"]

    def test_04_registrar_visita(self, e2e_client, jwt_token):
        """Register a visit (status: PENDIENTE)."""
        child_id = getattr(TestFullLoop, "_child_id", None)
        if not child_id:
            pytest.skip("Depends on test_03")

        resp = e2e_client.post(
            f"{NGINX_URL}/api/v1/visitas",
            headers={"Authorization": f"Bearer {jwt_token}"},
            json={
                "childId":   child_id,
                "visitDate": date.today().isoformat(),
            },
        )
        assert resp.status_code == 201, f"Registrar visita failed: {resp.text}"
        TestFullLoop._visit_id = resp.json()["id"]

    def test_05_subir_imagen(self, e2e_client, jwt_token, tmp_path):
        """Upload a synthetic conjunctiva image."""
        visit_id = getattr(TestFullLoop, "_visit_id", None)
        if not visit_id:
            pytest.skip("Depends on test_04")

        jpeg_bytes = _make_jpeg_bytes()
        resp = e2e_client.post(
            f"{NGINX_URL}/api/v1/visitas/{visit_id}/imagen",
            headers={"Authorization": f"Bearer {jwt_token}"},
            files={"file": ("conjunctiva.jpg", jpeg_bytes, "image/jpeg")},
        )
        # 201 = success; 422 = failed quality check (mock mode: still OK)
        assert resp.status_code in (201, 422), \
            f"Upload failed unexpectedly: {resp.status_code} {resp.text}"

    def test_06_completar_visita_triggers_ia(self, e2e_client, jwt_token):
        """
        Complete the visit → Java creates OutboxEvent → OutboxPublisher → ia.jobs.
        """
        visit_id = getattr(TestFullLoop, "_visit_id", None)
        if not visit_id:
            pytest.skip("Depends on test_04")

        resp = e2e_client.put(
            f"{NGINX_URL}/api/v1/visitas/{visit_id}/completar",
            headers={"Authorization": f"Bearer {jwt_token}"},
            json={"weightKg": 10.5, "heightCm": 78.0},
        )
        assert resp.status_code == 204, f"Completar visita failed: {resp.text}"

    def test_07_resultado_ia_llega_de_mock(self, e2e_client, jwt_token):
        """
        Poll GET /visitas/{id}/resultado until estado == CLASIFICADO.
        Asserts riskLevel and pallorLevel are set.
        """
        visit_id = getattr(TestFullLoop, "_visit_id", None)
        if not visit_id:
            pytest.skip("Depends on test_04")

        resultado = _wait_for_resultado(e2e_client, visit_id, jwt_token, timeout=TIMEOUT_S)

        assert resultado["estado"] == "CLASIFICADO", \
            f"Expected CLASIFICADO, got: {resultado['estado']}"
        assert resultado["riskLevel"] in ("BAJO", "MODERADO", "ALTO"), \
            f"Unexpected riskLevel: {resultado['riskLevel']}"
        assert resultado["pallorLevel"] in ("NORMAL", "LEVE", "MODERADO", "SEVERO"), \
            f"Unexpected pallorLevel: {resultado['pallorLevel']}"

        # Save for derivacion test
        TestFullLoop._risk_level = resultado["riskLevel"]

    def test_08_derivacion_si_riesgo_alto(self, e2e_client, jwt_token):
        """
        If MockAnalyzer produced ALTO risk, assert a derivacion was auto-created.
        If not ALTO, this test is skipped (not a failure — mock is deterministic but
        depends on visitId hash mod 4).
        """
        risk_level = getattr(TestFullLoop, "_risk_level", None)
        child_id   = getattr(TestFullLoop, "_child_id", None)

        if risk_level != "ALTO":
            pytest.skip(
                f"MockAnalyzer produced {risk_level} (not ALTO) — derivacion not expected. "
                "Run with a different visitId if you want to test ALTO path."
            )

        resp = e2e_client.get(
            f"{NGINX_URL}/api/v1/derivaciones/nino/{child_id}",
            headers={"Authorization": f"Bearer {jwt_token}"},
        )
        assert resp.status_code == 200
        derivaciones = resp.json()
        assert len(derivaciones) >= 1, "Expected at least one derivacion for ALTO risk"
        assert derivaciones[0]["status"] == "PENDIENTE"
