# ─── AnemiaGuard ia-api — Multi-mode Dockerfile ──────────────────────────────
# Mode 1 (CPU/mock):  docker build .
# Mode 2 (GPU/real):  docker build --build-arg GPU_SUPPORT=true .

ARG GPU_SUPPORT=false

# ── CPU base (default) ────────────────────────────────────────────────────────
FROM python:3.11-slim AS base-false

# ── GPU base ──────────────────────────────────────────────────────────────────
FROM nvidia/cuda:12.1.0-cudnn8-runtime-ubuntu22.04 AS base-true
RUN apt-get update && apt-get install -y --no-install-recommends \
        python3.11 python3.11-distutils python3-pip \
    && ln -sf /usr/bin/python3.11 /usr/bin/python \
    && ln -sf /usr/bin/pip3 /usr/bin/pip \
    && rm -rf /var/lib/apt/lists/*

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM base-${GPU_SUPPORT} AS runtime

# System deps for OpenCV
RUN apt-get update && apt-get install -y --no-install-recommends \
        libglib2.0-0 libsm6 libxext6 libxrender-dev libgl1 \
    && rm -rf /var/lib/apt/lists/*

# Non-root user (security requirement)
RUN groupadd -r iauser && useradd -r -g iauser -d /app -s /sbin/nologin iauser

WORKDIR /app

# Install dependencies as root first, then drop privileges
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

# For GPU mode: install CUDA-enabled PyTorch
ARG GPU_SUPPORT=false
RUN if [ "$GPU_SUPPORT" = "true" ]; then \
        pip install --no-cache-dir \
            torch==2.3.0+cu121 \
            torchvision==0.18.0+cu121 \
            --index-url https://download.pytorch.org/whl/cu121; \
    fi

# Copy application code
COPY --chown=iauser:iauser . .

# Runtime directories (owned by app user)
RUN mkdir -p /app/uploads/conjuntiva /app/chroma_db /app/.cache/huggingface \
    && chown -R iauser:iauser /app

# Switch to non-root user
USER iauser

ENV IA_ANALYZER_MODE=mock
ENV HF_HOME=/app/.cache/huggingface

EXPOSE 8000

CMD ["python", "-m", "uvicorn", "ia_service.main:app", "--host", "0.0.0.0", "--port", "8000"]
