import uuid
from contextvars import ContextVar
from starlette.middleware.base import BaseHTTPMiddleware
from starlette.requests import Request

# ContextVar so each async request has its own request_id
# (safe across concurrent requests in the same event loop)
_request_id_var: ContextVar[str] = ContextVar("request_id", default="-")

def get_request_id() -> str:
    """Returns the current request's ID. Safe to call from anywhere in the call stack."""
    return _request_id_var.get()

class RequestIdMiddleware(BaseHTTPMiddleware):
    async def dispatch(self, request: Request, call_next):
        request_id = request.headers.get("X-Request-Id") or str(uuid.uuid4())
        token = _request_id_var.set(request_id)
        try:
            response = await call_next(request)
            response.headers["X-Request-Id"] = request_id
            return response
        finally:
            _request_id_var.reset(token)
