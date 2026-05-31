"""
Singleton lazy loader for Qwen2.5-VL model + processor.

Design:
  - Model loads ONCE on the first inference call (not at startup — cold start ~30s).
  - Thread-safe: uses threading.Lock (asyncio tasks can call ensure_loaded concurrently
    — only the first call actually loads; the rest wait and return the cached instance).
  - Blocking load runs in the default ThreadPoolExecutor via run_in_executor.

GPU notes:
  - device_map="auto" lets accelerate distribute layers across available GPUs/CPU.
  - Do NOT call inputs.to("cuda") manually — accelerate already handles placement.
  - torch.float16 halves VRAM vs float32 (14B params → ~14 GB in float16).
  - bfloat16 preferred if GPU supports it (A100/H100/4090); falls back to float16.
"""
from __future__ import annotations

import asyncio
import logging
import threading
from typing import Optional

logger = logging.getLogger(__name__)

_model     = None
_processor = None
_lock      = threading.Lock()  # serialise concurrent first-load callers


def _load_blocking(model_name: str) -> None:
    """Blocking load — MUST be called from a thread pool, not the event loop."""
    global _model, _processor

    with _lock:
        if _model is not None:
            return  # Already loaded by a concurrent caller

        logger.info("Cargando %s (esto tarda ~30s en la primera ejecución)…", model_name)
        import torch
        from transformers import AutoProcessor, Qwen2_5_VLForConditionalGeneration

        # Choose the best dtype the hardware supports
        dtype = torch.bfloat16 if torch.cuda.is_bf16_supported() else torch.float16

        _processor = AutoProcessor.from_pretrained(
            model_name,
            # min_pixels / max_pixels control the image resolution fed to the vision tower
            min_pixels=256 * 28 * 28,
            max_pixels=512 * 28 * 28,
        )
        _model = Qwen2_5_VLForConditionalGeneration.from_pretrained(
            model_name,
            torch_dtype=dtype,
            device_map="auto",   # let accelerate handle multi-GPU / CPU offload
        )
        _model.eval()
        logger.info(
            "Modelo %s cargado. dtype=%s  device_map=%s",
            model_name, dtype, _model.hf_device_map,
        )


async def ensure_loaded(model_name: str) -> tuple:
    """
    Guarantee the model is loaded before inference.
    Safe to call multiple times — returns immediately after the first load.
    """
    if _model is None:
        loop = asyncio.get_running_loop()
        await loop.run_in_executor(None, _load_blocking, model_name)
    return _model, _processor


def is_loaded() -> bool:
    return _model is not None
