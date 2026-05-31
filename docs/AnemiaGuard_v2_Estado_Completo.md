# AnemiaGuard v2 — Estado completo del proyecto

> **Fecha:** 2026-05-30 · **Stack:** Java 21 (Spring Boot 3.3) + Python 3.11 (FastAPI + Qwen2.5-VL)
> **Contexto:** UPC 2026 · DESCO · Tamizaje de anemia infantil por palidez conjuntival

---

## Índice

1. [Resumen ejecutivo](#1-resumen-ejecutivo)
2. [Lo que está COMPLETO en Java](#2-lo-que-está-completo-en-java)
3. [Lo que FALTA implementar en Python](#3-lo-que-falta-implementar-en-python)
4. [Herramienta de análisis visual: Qwen2.5-VL-7B](#4-herramienta-de-análisis-visual-qwen25-vl-7b)
5. [Contrato de comunicación Java ↔ Python](#5-contrato-de-comunicación-java--python)
6. [Estado consolidado del proyecto](#6-estado-consolidado-del-proyecto)

---

## 1. Resumen ejecutivo

El proyecto tiene **dos microservicios**: Java maneja todo el negocio, seguridad y transaccionalidad; Python maneja exclusivamente la inferencia IA (visión + clasificación de riesgo). Actualmente **Java está al 100%** del Sprint 1. Python **no existe todavía** — está diseñado en la documentación pero sin código.

```
┌─────────────────────────────────────────────────────────────┐
│                    ESTADO ACTUAL                             │
│                                                             │
│  Java (ms-anemiguard + ms-patient)  ✅ COMPLETO             │
│  Infraestructura (Nginx, Redis, PG, Grafana) ✅ COMPLETO     │
│  Python (ia-api)                    ❌ NO EXISTE             │
│  Frontend (Flutter/React)           ❌ NO EXISTE             │
└─────────────────────────────────────────────────────────────┘
```

---

## 2. Lo que está COMPLETO en Java

### 2.1 ms-anemiguard — Autenticación y usuarios

**Tests:** ~18 | **Commits:** 5

| Componente | Detalle |
|---|---|
| **Auth JWT** | Login con bcrypt, refresh token, logout (JTI blacklist) |
| **Rate limiting** | Bucket4j (5 intentos/15 min en `/auth/login`) |
| **5 roles** | ADMIN, SUPERVISOR, PROMOTOR, MEDICO, READONLY |
| **RBAC** | `@PreAuthorize` por endpoint |
| **Audit log** | Trigger PostgreSQL append-only, inmutable |
| **ArchUnit** | 3 reglas activas: domain puro, controllers no llaman repos, capas respetadas |
| **GlobalExceptionHandler** | ProblemDetail RFC 9457 + MDC requestId en todas las respuestas |
| **DomainException jerarquía** | `InvalidCredentialsException` → 401, `AccountDisabledException` → 403 |
| **ValidBirthDate** | Custom `@Constraint` (ventana 180–1080 días) |

**Endpoints disponibles:**

```
POST   /api/v1/auth/login               → JWT access + refresh token
POST   /api/v1/auth/refresh             → nuevo access token
POST   /api/v1/auth/logout              → revoca JTI en blacklist
GET    /api/v1/admin/users              → listar usuarios (ADMIN)
GET    /api/v1/admin/users/{id}         → obtener usuario (ADMIN)
POST   /api/v1/admin/users              → crear usuario (ADMIN)
PUT    /api/v1/admin/users/{id}         → actualizar usuario (ADMIN)
DELETE /api/v1/admin/users/{id}         → soft delete (ADMIN)
POST   /api/v1/admin/users/{id}/roles   → asignar roles (ADMIN)
```

---

### 2.2 ms-patient — Datos clínicos + Integración IA

**Tests:** 65 | **Commits:** 22

#### Arquitectura hexagonal implementada

```
api/          → Controllers + DTOs + ExceptionHandler (ProblemDetail)
application/  → 14 Use Cases + ports (IaService, ImageStorage)
domain/       → Child, Visit, Guardian, HouseholdData, ConjunctivaImage,
                VisionAssessment, RiskClassification, Referral +
                PallorLevel (VO), RiskLevel (enum), Sex (enum), VisitStatus (enum)
infrastructure/ → Repos JPA, Feign ACL, RedisStreamPublisher,
                  IaResultConsumer, IaRecordProcessor, LocalFileStorageAdapter
security/     → JwtAuthenticationFilter + MdcRequestIdFilter
shared/       → ValidBirthDate, HashUtils, ReporteZonaQuery (JdbcTemplate)
```

#### Use Cases implementados

| Use Case | Descripción | Patrón clave |
|---|---|---|
| `EmpadronarNinoUseCase` | Registro niño + guardianes + hogar | Factory Method + Domain Event |
| `BuscarNinosUseCase` | Búsqueda paginada con RBAC row-level | Specification Pattern |
| `ConsultarHistorialUseCase` | Visitas de un niño | — |
| `RegistrarVisitaUseCase` | Crea visita en PENDIENTE | — |
| `CompletarVisitaUseCase` | Peso/talla + → PENDIENTE_IA + OutboxEvent | Outbox Pattern |
| `SincronizarBatchUseCase` | Sync offline N items | REQUIRES_NEW por item |
| `SyncItemService` | Helper REQUIRES_NEW (aislamiento por item) | Spring Proxy inter-bean |
| `SubirImagenUseCase` | Upload multipart → hash → storage → validación IA | ImageStorage port (swappable) |
| `EncolarAnalisisIaUseCase` | Crea OutboxEvent para análisis async | Outbox Pattern |
| `ConsultarResultadoIaUseCase` | Retorna imagen + evaluación + riesgo de una visita | CQRS read |
| `CrearDerivacionUseCase` | @EventListener → crea Referral si risk=ALTO | Domain Events |
| `ConsultarDerivacionesUseCase` | Lista derivaciones por estado o por niño | — |
| `AtenderDerivacionUseCase` | Marca derivación como ATENDIDO | — |
| `ReporteZonaQueryImpl` | SQL cross-schema clinical+ia, agregado por zona | CQRS-lite JdbcTemplate |

#### Infraestructura IA implementada (lado Java)

| Componente | Qué hace |
|---|---|
| `IaServiceClient` | Feign client package-private, espejo del JSON Python |
| `IaServiceAdapter` | ACL — traduce JSON externo ↔ dominio, `@CircuitBreaker` con fallback graceful |
| `FeignInterceptor` | Añade `X-Internal-Key` + `X-Request-Id` (MDC) en cada llamada a Python |
| `OutboxPublisher` | `@Scheduled` cada 1s — publica `clinical.outbox_events` pendientes a Redis Stream `ia.jobs` |
| `IaResultConsumer` | `@Scheduled` cada 1s — lee Redis Stream `ia.results` con `XREADGROUP` |
| `IaRecordProcessor` | `@Transactional` por record separado — actualiza Visit, publica evento si ALTO |
| `LocalFileStorageAdapter` | Implementación dev del port `ImageStorage` — guarda bytes en disco (swap-able por S3) |
| `RedisStreamPublisher` | Helper para `StringRedisTemplate.opsForStream().add()` |

#### Endpoints disponibles

```
POST   /api/v1/ninos                      → empadronar niño (PROMOTOR, ADMIN)
GET    /api/v1/ninos                      → buscar (todos los roles)
GET    /api/v1/ninos/{id}/historial       → visitas del niño

POST   /api/v1/visitas                    → registrar visita (PROMOTOR)
PUT    /api/v1/visitas/{id}/completar     → completar + encola IA (PROMOTOR)
GET    /api/v1/visitas/{id}/resultado     → resultado IA: imagen + evaluación + riesgo
POST   /api/v1/visitas/sync               → batch sync offline (PROMOTOR)
POST   /api/v1/visitas/{id}/imagen        → upload multipart imagen conjuntiva (PROMOTOR)

GET    /api/v1/derivaciones               → listar derivaciones por estado (ADMIN, SUPERVISOR, MEDICO)
GET    /api/v1/derivaciones/nino/{id}     → derivaciones de un niño
PUT    /api/v1/derivaciones/{id}/atender  → marcar como ATENDIDO (ADMIN, MEDICO)

GET    /api/v1/reportes/zona              → reporte agregado cross-schema (ADMIN, SUPERVISOR)
```

#### Patrones arquitecturales activos

| Patrón | Dónde |
|---|---|
| Outbox Pattern | `CompletarVisitaUseCase` + `OutboxPublisher` — garantía at-least-once |
| Anti-Corruption Layer | `IaServiceClient` + `IaServiceAdapter` |
| Circuit Breaker | Resilience4j en `IaServiceAdapter.validarImagen` (fallback → pendiente) |
| CQRS-lite | `ReporteZonaQueryImpl` — JdbcTemplate, no pasa por JPA |
| Saga / Choreography | Visit → OutboxEvent → Redis → Python → ia.results → IaResultConsumer |
| REQUIRES_NEW | `SyncItemService` — fallo en item N no revierte items 1..N-1 |
| Domain Events | `ChildEnrolledEvent`, `RiskClassifiedEvent` → `@EventListener` → acciones secundarias |
| Specification | `ChildSpecs.search()` — filtros dinámicos componibles |
| Factory Method | `Child.empadronar()`, `Guardian.from()`, `ReferralFactory.fromRiskClassification()` |
| Value Object | `PallorLevel` record con validación en compact constructor |

---

## 3. Lo que FALTA implementar en Python

El servicio Python debe vivir en un nuevo directorio `ia-api/` en el raíz del proyecto.

### 3.1 Estructura del proyecto Python

```
ia-api/
├── Dockerfile                          # FROM python:3.11-slim con CUDA support
├── requirements.txt
├── alembic/                            # migraciones del schema ia (alternativa a Flyway)
│   └── versions/
│       └── 001_ia_tables.py            # creates ia.* tables (ya creadas por V003 de Java en Sprint 0)
├── ia_service/
│   ├── main.py                         # FastAPI app + lifespan
│   ├── config.py                       # Settings (Pydantic BaseSettings)
│   │
│   ├── api/                            # Endpoints HTTP internos (puerto 8000)
│   │   ├── dependencies.py             # verify_internal_key() → Depends()
│   │   ├── router_imagen.py            # POST /ia/imagen/validar
│   │   └── router_health.py            # GET /ia/health
│   │
│   ├── image_quality/                  # Módulo 1: validación pre-inferencia
│   │   ├── validator.py                # orquesta todos los checks de calidad
│   │   ├── brightness.py               # PIL ImageStat → score de luminosidad
│   │   ├── sharpness.py                # cv2.Laplacian → score de nitidez
│   │   └── eye_detector.py             # cv2 Haar cascade → detecta ojo en la imagen
│   │
│   ├── vision/                         # Módulo 2: inferencia Qwen2.5-VL
│   │   ├── model_loader.py             # carga modelo + processor (singleton, lazy)
│   │   ├── conjunctiva_analyzer.py     # prompt engineering + inferencia + parse
│   │   └── pallor_classifier.py        # mapea respuesta VL → PallorLevel enum
│   │
│   ├── rag/                            # Módulo 3: clasificación de riesgo con RAG
│   │   ├── pipeline.py                 # LangChain LCEL: retriever | prompt | llm | parser
│   │   ├── retriever.py                # ChromaDB query → top-5 fragmentos NTS-CRED
│   │   └── risk_classifier.py          # orquesta RAG → RiskLevel (bajo/moderado/alto)
│   │
│   ├── vectorstore/                    # Módulo 4: knowledge base NTS-CRED
│   │   ├── client.py                   # ChromaDB PersistentClient
│   │   ├── embedder.py                 # SentenceTransformer multilingual-e5-large
│   │   └── indexer.py                  # script one-time para indexar documentos NTS-CRED
│   │
│   ├── etl/                            # Módulo 5: validación de formularios clínicos
│   │   ├── schemas.py                  # Pydantic v2 — AnalizarConjuntivaJob, EtlNormalizarRequest
│   │   └── normalizer.py               # valida rangos, unidades SI, coherencia clínica
│   │
│   ├── workers/                        # Módulo 6: Redis Streams async
│   │   ├── job_consumer.py             # XREADGROUP ia.jobs → dispatch análisis
│   │   ├── result_publisher.py         # XADD ia.results {visitId, riskLevel}
│   │   └── dlq_handler.py              # después de N retries → ia.dlq + log
│   │
│   ├── db/                             # Módulo 7: escritura en schema ia (asyncpg)
│   │   ├── connection.py               # asyncpg pool
│   │   ├── vision_assessment_repo.py   # INSERT ia.vision_assessments
│   │   └── risk_classification_repo.py # INSERT ia.risk_classifications
│   │
│   └── middleware/
│       └── request_id.py              # lee X-Request-Id → logging MDC equivalente
```

### 3.2 Módulos por orden de implementación

#### 🔴 Crítico (sin esto el ciclo no funciona)

**Módulo 1 — Validación de imagen (`image_quality/`)**

```python
# image_quality/validator.py
from PIL import Image, ImageStat
import cv2, numpy as np, piexif

class ImageQualityValidator:
    def validate(self, image_bytes: bytes) -> ImageValidationResult:
        img = Image.open(io.BytesIO(image_bytes))

        # 1. Limpiar EXIF (privacidad — geolocalización del promotor)
        img_clean = piexif.remove(image_bytes)

        # 2. Score de brillo (0–1)
        stat = ImageStat.Stat(img.convert("L"))
        brightness_score = stat.mean[0] / 255.0

        # 3. Score de nitidez con Laplaciano
        gray = cv2.cvtColor(np.array(img), cv2.COLOR_RGB2GRAY)
        sharpness_score = min(cv2.Laplacian(gray, cv2.CV_64F).var() / 1000.0, 1.0)

        # 4. Detección de ojo (Haar cascade)
        eye_cascade = cv2.CascadeClassifier(cv2.data.haarcascades + "haarcascade_eye.xml")
        eyes = eye_cascade.detectMultiScale(gray, 1.1, 4)
        has_eye = len(eyes) > 0

        # Combinar scores
        overall = (brightness_score * 0.3 + sharpness_score * 0.4 + (1.0 if has_eye else 0.0) * 0.3)
        failed = []
        if brightness_score < 0.2: failed.append("imagen muy oscura")
        if sharpness_score < 0.1:  failed.append("imagen borrosa")
        if not has_eye:            failed.append("ojo no detectado")

        return ImageValidationResult(
            valid=overall >= 0.5 and has_eye,
            score=round(overall, 3),
            failed_reasons=failed
        )
```

**Módulo 6 — Worker Redis Streams (`workers/`)**

```python
# workers/job_consumer.py
import asyncio, redis.asyncio as redis

async def start_consumer(redis_client, analyzer):
    """Consume ia.jobs → analiza → publica ia.results"""
    while True:
        try:
            # XREADGROUP con blocking read de 5s
            messages = await redis_client.xreadgroup(
                "python-consumers", "ia-worker-1",
                {"ia.jobs": ">"}, count=5, block=5000
            )
            for stream, msgs in (messages or []):
                for msg_id, fields in msgs:
                    await process_job(redis_client, analyzer, msg_id, fields)
        except Exception as e:
            logger.error(f"Error en consumer: {e}")
            await asyncio.sleep(2)

async def process_job(redis_client, analyzer, msg_id, fields):
    visit_id = fields[b"visitId"].decode()
    try:
        result = await analyzer.analyze(visit_id, fields)
        await redis_client.xadd("ia.results", {
            "visitId": visit_id,
            "riskLevel": result.risk_level,  # "alto" | "moderado" | "bajo"
            "pallorLevel": result.pallor_level
        })
        await redis_client.xack("ia.jobs", "python-consumers", msg_id)
    except Exception as e:
        logger.error(f"Error analizando {visit_id}: {e}")
        # El ACK NO se hace → el mensaje queda pending para retry
        # Después de MAX_RETRIES → mover a ia.dlq
```

**Endpoint sync `POST /ia/imagen/validar`**

```python
# api/router_imagen.py
from fastapi import APIRouter, Depends, UploadFile
from .dependencies import verify_internal_key

router = APIRouter(prefix="/ia", dependencies=[Depends(verify_internal_key)])

@router.post("/imagen/validar")
async def validar_imagen(request: ImagenValidarRequest, validator: ImageQualityValidator = Depends()):
    """
    Llamado síncrono desde Java (<2s).
    Valida calidad de imagen SIN inferencia del modelo VL.
    """
    image_bytes = await storage.get(request.storage_path)
    result = validator.validate(image_bytes)
    return {
        "valid": result.valid,
        "score": result.score,
        "failed_reasons": result.failed_reasons
    }
```

#### 🟡 Importante (inferencia IA completa)

**Módulo 2 — Análisis visual Qwen2.5-VL (`vision/`)**

```python
# vision/conjunctiva_analyzer.py
from transformers import AutoProcessor, Qwen2_5_VLForConditionalGeneration
import torch

class ConjunctivaAnalyzer:
    def __init__(self):
        # Carga lazy al primer request (cold start ~30s en GPU)
        self._model = None
        self._processor = None

    def _load(self):
        self._processor = AutoProcessor.from_pretrained("Qwen/Qwen2.5-VL-7B-Instruct")
        self._model = Qwen2_5_VLForConditionalGeneration.from_pretrained(
            "Qwen/Qwen2.5-VL-7B-Instruct",
            torch_dtype=torch.float16,
            device_map="auto"              # distribución automática GPU/CPU
        )

    async def analyze_pallor(self, image_bytes: bytes) -> PallorAnalysisResult:
        if not self._model:
            self._load()

        messages = [{
            "role": "user",
            "content": [
                {"type": "image", "image": image_bytes},
                {"type": "text", "text": """Analiza la conjuntiva ocular de este niño.
                Evalúa el nivel de palidez (indicador de anemia).
                Responde SOLO con JSON:
                {
                  "pallor_level": "normal|leve|moderado|severo",
                  "pallor_score": 0.00,
                  "confidence": 0.00,
                  "observations": "descripción breve en español"
                }"""}
            ]
        }]

        text = self._processor.apply_chat_template(messages, add_generation_prompt=True)
        inputs = self._processor(text=[text], images=[image_bytes], return_tensors="pt").to("cuda")

        with torch.no_grad():
            output = self._model.generate(**inputs, max_new_tokens=256)

        response = self._processor.decode(output[0], skip_special_tokens=True)
        return self._parse_response(response)
```

**Módulo 3 — Clasificación de riesgo con RAG (`rag/`)**

```python
# rag/pipeline.py
from langchain_core.prompts import ChatPromptTemplate
from langchain_openai import ChatOpenAI   # apunta a vLLM local
from langchain_core.output_parsers import StrOutputParser

class RiskClassificationPipeline:
    def __init__(self, retriever, llm_url: str):
        llm = ChatOpenAI(
            base_url=f"{llm_url}/v1",   # vLLM OpenAI-compatible API
            model="gpt-oss-20b",
            api_key="not-needed"
        )
        prompt = ChatPromptTemplate.from_template("""
        Eres un especialista en anemia infantil según la NTS N°134-MINSA/2017-DGIESP.
        
        FRAGMENTOS NTS-CRED RELEVANTES:
        {context}
        
        DATOS DEL NIÑO:
        - Edad: {age_days} días
        - Nivel de palidez conjuntival: {pallor_level}
        - Score de palidez: {pallor_score}
        - Peso: {weight_kg} kg | Talla: {height_cm} cm
        
        Clasifica el RIESGO DE ANEMIA y responde SOLO con JSON:
        {{
          "risk_level": "bajo|moderado|alto",
          "determinant_factors": ["factor1", "factor2"],
          "justification_text": "explicación clínica",
          "recommended_action": "acción recomendada"
        }}
        """)
        self.chain = retriever | prompt | llm | StrOutputParser()

    async def classify(self, clinical_data: ClinicalData) -> RiskClassification:
        result = await self.chain.ainvoke(clinical_data.to_dict())
        return RiskClassification.parse(result)
```

#### 🟢 Complementario

**Módulo 4 — Knowledge base (`vectorstore/`)**

```python
# vectorstore/indexer.py — script one-time para indexar NTS-CRED
from sentence_transformers import SentenceTransformer
import chromadb

def index_nts_cred_documents(docs_path: str):
    """
    Indexa la NTS N°134-MINSA/2017-DGIESP (Norma Técnica de Salud CRED)
    Embeddings: intfloat/multilingual-e5-large (1024 dimensiones)
    """
    model = SentenceTransformer("intfloat/multilingual-e5-large")
    client = chromadb.PersistentClient(path="./chroma_db")
    collection = client.get_or_create_collection("nts_cred")

    # Cargar y chunkar el PDF de la norma
    chunks = load_and_chunk(docs_path)  # ~500 tokens por chunk con overlap
    embeddings = model.encode(["passage: " + c for c in chunks])
    collection.add(documents=chunks, embeddings=embeddings.tolist(),
                   ids=[f"chunk_{i}" for i in range(len(chunks))])
```

**Módulo 7 — Escritura en schema `ia` (`db/`)**

```python
# db/risk_classification_repo.py
class RiskClassificationRepo:
    async def save(self, pool, data: RiskClassificationData):
        async with pool.acquire() as conn:
            await conn.execute("""
                INSERT INTO ia.risk_classifications
                    (visit_id, risk_level, determinant_factors, justification_text,
                     normative_fragments, recommended_action, model_version)
                VALUES ($1, $2, $3::jsonb, $4, $5::jsonb, $6, $7)
                ON CONFLICT (visit_id) DO UPDATE SET
                    risk_level = EXCLUDED.risk_level,
                    classified_at = NOW()
            """, data.visit_id, data.risk_level.value,
                json.dumps(data.determinant_factors),
                data.justification_text,
                json.dumps(data.normative_fragments),
                data.recommended_action, data.model_version)
```

---

## 4. Herramienta de análisis visual: Qwen2.5-VL-7B

### ¿Qué es?

**Qwen2.5-VL-7B-Instruct** es un modelo de visión-lenguaje de Alibaba Cloud (open-source, Apache 2.0). Con 7 billones de parámetros, es capaz de:

- Analizar imágenes médicas con instrucciones en lenguaje natural
- Responder en formato JSON estructurado
- Operar en español sin fine-tuning adicional
- Ejecutarse en una GPU con 16GB VRAM (RTX 3090 / A4000)

### ¿Por qué este modelo para anemia?

| Criterio | Qwen2.5-VL-7B |
|---|---|
| **Capacidad multimodal** | Entiende imagen + texto en un solo forward pass |
| **Precisión visual** | Top-3 en benchmarks médicos OCR y análisis clínico |
| **Español nativo** | Entrenado con corpus multilingüe — responde en español sin traducción |
| **Tamaño manejable** | 7B params caben en 16GB VRAM con `torch.float16` |
| **Open source** | Apache 2.0 — sin costos de API, funciona offline (crítico para zonas remotas) |
| **Respuesta estructurada** | Con el prompt correcto devuelve JSON validable con Pydantic |

### Pipeline de análisis de conjuntiva

```
Imagen de conjuntiva ocular
         │
         ▼
┌────────────────────┐
│ image_quality/     │   Pillow + OpenCV
│ ImageValidator     │   → brightness, sharpness, eye detection
└────────┬───────────┘
         │ score ≥ 0.5 y ojo detectado
         ▼
┌────────────────────┐
│ vision/            │   Qwen2.5-VL-7B-Instruct
│ ConjunctivaAnalyzer│   → pallor_level: "normal|leve|moderado|severo"
└────────┬───────────┘   → pallor_score: 0.0–1.0
         │               → confidence: 0.0–1.0
         ▼
┌────────────────────┐
│ rag/               │   LangChain LCEL + vLLM (GPT-OSS-20B)
│ RiskClassifier     │   → retrieval ChromaDB (NTS-CRED)
└────────┬───────────┘   → risk_level: "bajo|moderado|alto"
         │               → determinant_factors: [...]
         ▼               → justification_text + recommended_action
┌────────────────────┐
│ db/                │   asyncpg
│ Repos ia.*         │   → INSERT ia.vision_assessments
└────────┬───────────┘   → INSERT ia.risk_classifications
         │
         ▼
  XADD ia.results {visitId, riskLevel, pallorLevel}
         │
         ▼
  Java IaResultConsumer → UPDATE visits.status = COMPLETADO
                        → Si ALTO: INSERT ia.referrals (automático)
```

### Recursos de hardware necesarios

| Componente | Mínimo | Recomendado |
|---|---|---|
| GPU VRAM | 16 GB (RTX 3090) | 24 GB (RTX 4090 / A5000) |
| RAM sistema | 32 GB | 64 GB |
| CPU | 8 cores | 16 cores |
| Almacenamiento | 100 GB SSD | 500 GB NVMe |
| CUDA | 11.8+ | 12.x |

### Alternativas si no hay GPU

Para desarrollo/testing sin GPU, opciones:

| Opción | Compromiso |
|---|---|
| **Qwen2.5-VL-3B** (versión pequeña) | Menos preciso pero corre en CPU (lento ~30s) |
| **API Qwen Cloud (dashscope)** | Requiere internet + costo por request |
| **Mock service** | Devuelve respuestas hardcodeadas para integración Java sin IA real |

---

## 5. Contrato de comunicación Java ↔ Python

### Sync — `POST /ia/imagen/validar` (< 2s)

**Java envía:**
```json
{
  "visit_id": "550e8400-e29b-41d4-a716-446655440000",
  "storage_path": "/app/uploads/conjuntiva/abc123.jpg"
}
```
**Headers:** `X-Internal-Key: {IA_INTERNAL_KEY}` · `X-Request-Id: {uuid}`

**Python responde:**
```json
{
  "valid": true,
  "score": 0.847,
  "failed_reasons": []
}
```

### Async — Redis Stream `ia.jobs` → `ia.results` (5–30s)

**Java publica en `ia.jobs`:**
```
visitId    = "550e8400-e29b-41d4-a716-446655440000"
```

**Python publica en `ia.results`:**
```
visitId    = "550e8400-e29b-41d4-a716-446655440000"
riskLevel  = "alto"          ← "bajo" | "moderado" | "alto"
pallorLevel = "severo"       ← "normal" | "leve" | "moderado" | "severo"
```

> **IMPORTANTE:** Java espera `riskLevel` en MAYÚSCULAS (`RiskLevel.valueOf(riskStr.toUpperCase())`). Python debe enviar en cualquier case — Java ya aplica `.toUpperCase()` antes del `valueOf()`.

### Reglas de frontera (qué NO puede cruzar)

| Restricción | Por qué |
|---|---|
| Python NO autentica usuarios finales | Java emite y verifica JWT. Python solo valida `X-Internal-Key` en red Docker interna. |
| Python NO escribe en `auth.*` ni `clinical.*` | `python_ia` DB user solo tiene `SELECT` sobre clinical y `ALL` sobre ia — Postgres bloquea cualquier intento. |
| Java NO carga modelos PyTorch | 800MB de dependencias GPU no pertenecen al servicio de negocio. |
| Python NO llama a Java | Flujo unidireccional: Java → Python para sync; Redis Streams para async. |

---

## 6. Estado consolidado del proyecto

```
JAVA (ms-anemiguard + ms-patient)                  ████████████ 100%
├── Autenticación + RBAC                            ████████████ ✅
├── CRUD clínico (niños, visitas, guardianes)       ████████████ ✅
├── Outbox Pattern + Redis publisher                ████████████ ✅
├── Feign ACL → Python IA                           ████████████ ✅
├── IaResultConsumer (lee ia.results)               ████████████ ✅
├── Derivaciones (crear, listar, atender)           ████████████ ✅
├── Resultados IA (endpoint consulta)               ████████████ ✅
├── ImageStorage real (multipart + local disk)      ████████████ ✅
├── Reportes CQRS-lite                              ████████████ ✅
└── Tests (65 tests, ArchUnit, WireMock)            ████████████ ✅

INFRAESTRUCTURA                                     ████████████ 100%
├── PostgreSQL 3 schemas + 2 users                  ████████████ ✅
├── Redis (Streams + rate limiting)                 ████████████ ✅
├── Nginx gateway (rutas actualizadas)              ████████████ ✅
├── Prometheus + Grafana + Loki + Promtail          ████████████ ✅
└── Docker Compose completo                         ████████████ ✅

PYTHON (ia-api)                                     ░░░░░░░░░░░░  0%
├── image_quality/ (Pillow + OpenCV)                ░░░░░░░░░░░░ ❌
├── vision/ (Qwen2.5-VL-7B)                         ░░░░░░░░░░░░ ❌
├── rag/ (LangChain + vLLM + ChromaDB)              ░░░░░░░░░░░░ ❌
├── workers/ (Redis Streams async)                  ░░░░░░░░░░░░ ❌
├── db/ (asyncpg → ia.*)                            ░░░░░░░░░░░░ ❌
├── api/ (FastAPI endpoints)                        ░░░░░░░░░░░░ ❌
└── vectorstore/ (NTS-CRED embeddings)              ░░░░░░░░░░░░ ❌

FRONTEND (Flutter / React)                          ░░░░░░░░░░░░  0%
```

### Próximos pasos recomendados

1. **Sprint 2A** — Crear `ia-api/` con módulos 1 + 6 (imagen quality + worker Redis) — el ciclo async funciona aunque sin inferencia real (devuelve mock)
2. **Sprint 2B** — Integrar Qwen2.5-VL-7B (módulo 2) — requiere GPU disponible
3. **Sprint 2C** — Indexar NTS-CRED en ChromaDB + RAG pipeline (módulo 3 + 4)
4. **Sprint 3** — Piloto con 10 promotores DESCO, 200 niños reales
5. **Sprint 4** — Observabilidad activa + RAGAS eval del pipeline RAG
6. **Sprint 5** — Migración Docker Compose → K3s

---

*AnemiaGuard v2 · Estado completo Java + Python · 2026-05-30 · DESCO — UPC 2026*
