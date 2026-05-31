# Schemas moved to their respective routers.
# This file is kept for backward-compatibility imports during refactor.
from ia_service.api.router_imagen import ImagenValidarRequest, ImagenValidarResponse

__all__ = ["ImagenValidarRequest", "ImagenValidarResponse"]
