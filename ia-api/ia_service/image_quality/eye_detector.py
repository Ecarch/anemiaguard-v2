"""Eye detection using Haar cascade (haarcascade_eye.xml)."""
import numpy as np
from PIL import Image

try:
    import cv2
    _EYE_CASCADE = cv2.CascadeClassifier(
        cv2.data.haarcascades + "haarcascade_eye.xml"
    )
    _CV2_AVAILABLE = True
except ImportError:
    _CV2_AVAILABLE = False
    _EYE_CASCADE = None


def has_eye(img: Image.Image) -> bool:
    """
    Returns True if at least one eye is detected in the image.
    Falls back to True (assume eye present) if OpenCV is not installed.
    """
    if not _CV2_AVAILABLE or _EYE_CASCADE is None:
        return True

    gray = np.array(img.convert("L"))
    eyes = _EYE_CASCADE.detectMultiScale(
        gray,
        scaleFactor=1.1,
        minNeighbors=4,
        minSize=(20, 20),
    )
    return len(eyes) > 0
