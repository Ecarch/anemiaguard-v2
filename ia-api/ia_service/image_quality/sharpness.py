"""Sharpness score using OpenCV Laplacian variance."""
import numpy as np
from PIL import Image

try:
    import cv2
    _CV2_AVAILABLE = True
except ImportError:
    _CV2_AVAILABLE = False


def score(img: Image.Image) -> float:
    """
    Returns sharpness in [0, 1]:
        min(laplacian_variance / 1000, 1.0)

    Falls back to 1.0 (assume sharp) if OpenCV is not installed.
    """
    if not _CV2_AVAILABLE:
        return 1.0

    gray = np.array(img.convert("L"))
    variance = cv2.Laplacian(gray, cv2.CV_64F).var()
    return float(min(variance / 1000.0, 1.0))
