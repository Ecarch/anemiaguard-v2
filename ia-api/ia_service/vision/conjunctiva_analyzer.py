"""
Conjunctiva pallor analysis using Qwen2.5-VL-7B-Instruct.

Bugs fixed vs. earlier draft:
  1. Images passed as PIL.Image to processor via qwen_vl_utils.process_vision_info,
     NOT as raw bytes (the processor cannot handle raw bytes for vision inputs).
  2. With device_map="auto" we call inputs.to(model.device) — accelerate places layers
     across devices; moving inputs to model.device aligns the embedding layer.
  3. Generated tokens trimmed BEFORE decoding:
       generated_ids_trimmed = [out[len(in_):] for in_, out in zip(input_ids, output_ids)]
     Without this, processor.batch_decode returns the full prompt + answer, and the
     JSON parser sees the prompt text and fails.
  4. torch.no_grad() wraps the generate() call to disable gradient tracking.
"""
from __future__ import annotations

import asyncio
import json
import logging
import re
from typing import Optional

import torch
from PIL import Image
from pydantic import BaseModel, field_validator

from ia_service.config import settings
from ia_service.vision.model_loader import ensure_loaded

logger = logging.getLogger(__name__)

# ── Prompt ────────────────────────────────────────────────────────────────────

_PROMPT = (
    "Analiza la conjuntiva ocular (párpado inferior) de este niño. "
    "Evalúa el nivel de palidez como indicador de anemia. "
    "Responde SOLO con JSON válido, sin texto adicional:\n"
    '{"pallor_level":"normal|leve|moderado|severo",'
    '"pallor_score":0.00,"confidence":0.00,"observations":"..."}'
)

_VALID_PALLOR = {"normal", "leve", "moderado", "severo"}


# ── Result model ──────────────────────────────────────────────────────────────

class PallorAnalysisResult(BaseModel):
    pallor_level: str
    pallor_score: float
    confidence: float
    observations: str = ""

    @field_validator("pallor_level")
    @classmethod
    def normalise_level(cls, v: str) -> str:
        v = v.lower().strip()
        if v not in _VALID_PALLOR:
            raise ValueError(f"pallor_level '{v}' not in {_VALID_PALLOR}")
        return v

    @field_validator("pallor_score", "confidence", mode="before")
    @classmethod
    def clamp(cls, v) -> float:
        return max(0.0, min(1.0, float(v)))

    @classmethod
    def low_confidence_fallback(cls, reason: str = "") -> "PallorAnalysisResult":
        """Safe default used when parsing or inference fails."""
        return cls(
            pallor_level="moderado",
            pallor_score=0.5,
            confidence=0.0,      # signals human review needed
            observations=f"[LOW_CONFIDENCE] {reason}"[:200],
        )


# ── JSON extraction ───────────────────────────────────────────────────────────

def _extract_json(text: str) -> dict:
    """
    Robustly extract the first JSON object from model output.
    Handles: clean JSON, JSON wrapped in markdown ``` blocks, JSON buried in prose.
    """
    # Strip markdown fences
    text = re.sub(r"```(?:json)?\s*", "", text, flags=re.IGNORECASE).strip()

    # Attempt direct parse
    try:
        return json.loads(text)
    except json.JSONDecodeError:
        pass

    # Walk character-by-character to find first balanced {...}
    depth, start = 0, None
    for i, ch in enumerate(text):
        if ch == "{":
            depth += 1
            if start is None:
                start = i
        elif ch == "}":
            depth -= 1
            if depth == 0 and start is not None:
                try:
                    return json.loads(text[start : i + 1])
                except json.JSONDecodeError:
                    start = None  # reset and keep looking
    return {}


def _parse_pallor(raw: str) -> PallorAnalysisResult:
    data = _extract_json(raw)
    try:
        return PallorAnalysisResult(**data)
    except Exception as exc:
        logger.warning("Pallor parse failed (%s) — raw: %r", exc, raw[:300])
        return PallorAnalysisResult.low_confidence_fallback(str(exc))


# ── Inference ─────────────────────────────────────────────────────────────────

def _infer_blocking(model, processor, pil_image: Image.Image) -> str:
    """
    Run one forward pass. MUST be called from a thread pool (blocking).

    Key correctness points:
      - process_vision_info extracts PIL images from the messages dict in the format
        qwen_vl_utils expects; passing raw PIL directly to processor is not supported.
      - inputs.to(model.device): with device_map="auto", model.device is the device of
        the embedding layer — all inputs must live there before the forward pass.
      - Trim prompt tokens before decoding (Bug #3 in Prompt 6).
    """
    from qwen_vl_utils import process_vision_info  # qwen-vl-utils package

    messages = [{
        "role": "user",
        "content": [
            {"type": "image", "image": pil_image},
            {"type": "text",  "text": _PROMPT},
        ],
    }]

    text_prompt = processor.apply_chat_template(
        messages, tokenize=False, add_generation_prompt=True
    )
    image_inputs, video_inputs = process_vision_info(messages)

    inputs = processor(
        text=[text_prompt],
        images=image_inputs,
        videos=video_inputs,
        padding=True,
        return_tensors="pt",
    )
    # Move to the embedding layer's device (Bug #2 fix)
    inputs = inputs.to(model.device)

    with torch.no_grad():
        generated_ids = model.generate(**inputs, max_new_tokens=256)

    # Trim prompt tokens (Bug #3 fix)
    trimmed = [
        out_ids[len(in_ids):]
        for in_ids, out_ids in zip(inputs["input_ids"], generated_ids)
    ]

    results = processor.batch_decode(
        trimmed,
        skip_special_tokens=True,
        clean_up_tokenization_spaces=False,
    )
    return results[0] if results else ""


# ── Public API ────────────────────────────────────────────────────────────────

async def analyze_conjunctiva(storage_path: str) -> PallorAnalysisResult:
    """
    Load image → load model (lazy singleton) → infer → parse.
    Inference runs in thread pool to avoid blocking the async event loop.
    """
    # Load image
    try:
        img = Image.open(storage_path).convert("RGB")
        img.thumbnail((512, 512))   # keep VRAM manageable
    except Exception as exc:
        logger.error("Cannot open %s: %s", storage_path, exc)
        return PallorAnalysisResult.low_confidence_fallback(f"image_error:{exc}")

    # Ensure model is loaded (cold start on first call)
    model, processor = await ensure_loaded(settings.model_name)

    # Run blocking inference in thread pool
    loop = asyncio.get_running_loop()
    try:
        raw_text = await loop.run_in_executor(
            None, _infer_blocking, model, processor, img
        )
        logger.debug("Raw model output for %s: %r", storage_path, raw_text[:300])
    except Exception as exc:
        logger.error("Inference error for %s: %s", storage_path, exc, exc_info=True)
        return PallorAnalysisResult.low_confidence_fallback(f"inference_error:{exc}")

    return _parse_pallor(raw_text)
