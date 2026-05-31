# ia-api — AnemiaGuard IA Service

Microservicio Python de inferencia IA para detección de anemia por palidez conjuntival.

## Modos de operación

| `IA_ANALYZER_MODE` | Descripción | GPU requerida |
|---|---|---|
| `mock` (default) | Resultados deterministas sin modelo. Cierra el ciclo async completo. | No |
| `real` | Qwen2.5-VL-7B — análisis visual real de conjuntiva. | **Sí** |

---

## Requisitos de hardware — Modo REAL

### Mínimo (desarrollo)

| Componente | Mínimo |
|---|---|
| GPU VRAM | **16 GB** (RTX 3090 / RTX 4080 / A4000) |
| RAM sistema | 32 GB |
| Almacenamiento | 30 GB (modelo Qwen en caché HuggingFace) |
| CUDA | 11.8+ |
| OS | Linux (recomendado); Windows con WSL2 |

### Recomendado (producción piloto)

| Componente | Recomendado |
|---|---|
| GPU VRAM | **24 GB** (RTX 4090 / A5000 / A10) |
| RAM | 64 GB |
| CUDA | 12.1+ |

### Por qué 16 GB mínimo

Qwen2.5-VL-7B en `torch.float16` ocupa ~14 GB de VRAM.
El overhead del framework más el batch de imagen consume los 2 GB restantes.
Con menos VRAM el modelo intentará hacer offload a CPU, degradando la latencia a
varios minutos por inferencia (inaceptable para el pipeline async).

---

## Arranque rápido

```bash
# 1. Copiar variables de entorno
cp .env.example .env.local

# 2. Modo MOCK (sin GPU — ciclo completo simulado)
docker compose --env-file .env.local up --build -d

# 3. Verificar
curl http://localhost:8000/ia/health
# {"status": "ok", "service": "ia-api"}

# 4. Modo REAL (con NVIDIA GPU)
docker compose -f docker-compose.yml -f docker-compose.gpu.yml \
  --env-file .env.local up --build -d ia-api
```

## Indexar la base de conocimiento NTS-CRED (Sprint 2C)

```bash
# Descargar la NTS N°134-MINSA/2017-DGIESP (PDF oficial MINSA)
# Luego indexar:
docker exec anemiaguard-ia-api \
  python scripts/index_nts_cred.py --pdf /data/nts_cred_n134.pdf
```

---

## Arquitectura interna

```
ia_service/
├── api/             → Endpoints HTTP (FastAPI, puerto 8000, NO expuesto vía Nginx)
├── image_quality/   → Validación calidad de imagen (Pillow + OpenCV, sin GPU)
├── vision/          → Análisis visual Qwen2.5-VL (requiere GPU en modo real)
├── analyzers/       → mock_analyzer.py | real_analyzer.py (detrás del flag)
├── rag/             → RAG con ChromaDB + NTS-CRED (Sprint 2C)
├── etl/             → Validación datos clínicos NTS-CRED (Pydantic v2)
├── workers/         → Redis Streams consumer (ia.jobs → ia.results)
└── db/              → asyncpg: read clinical.*, write ia.*
```

## Contrato con Java

| Operación | Tipo | Tecnología |
|---|---|---|
| `POST /ia/imagen/validar` | Sync <2s | OpenFeign + Resilience4j |
| `POST /ia/etl/normalizar` | Sync <500ms | OpenFeign |
| `ia.jobs` → análisis → `ia.results` | Async 5-30s | Redis Streams XREADGROUP |
| `ia.dlq` | DLQ tras 3 reintentos | Redis Streams |

**Seguridad:** `X-Internal-Key` (header). Solo accesible desde red Docker interna — Nginx
bloquea todas las rutas `/ia/` con retorno 404.
