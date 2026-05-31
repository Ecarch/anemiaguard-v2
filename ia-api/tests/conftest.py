import pytest
import fakeredis.aioredis as fakeredis_aio
from ia_service.analyzers.mock_analyzer import MockAnalyzer

@pytest.fixture
def mock_analyzer():
    return MockAnalyzer()

@pytest.fixture
def sample_visit_id():
    return "550e8400-e29b-41d4-a716-446655440000"

@pytest.fixture
async def fake_redis():
    """In-memory Redis for tests."""
    client = fakeredis_aio.FakeRedis()
    yield client
    await client.aclose()
