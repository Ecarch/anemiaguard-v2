"""Luminance score using PIL ImageStat."""
from PIL import Image, ImageStat


def score(img: Image.Image) -> float:
    """Returns brightness in [0, 1]: mean luminance of the L channel / 255."""
    gray = img.convert("L")
    return ImageStat.Stat(gray).mean[0] / 255.0
