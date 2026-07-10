# AnemiaguardV2 — Arquitectura del Sistema

> **Proyecto:** Tamizaje de anemia infantil por palidez conjuntival  
> **Stack:** Java 21 · Python 3.11 · Next.js 15 · Flutter 3.x  
> **Organización:** DESCO · UPC 2026  
> **Fecha:** 2026-06-01

---

## 1. Vista General del Sistema

```
╔══════════════════════════════════════════════════════════════════╗
║                          CLIENTES                                ║
╠═══════════════════════════╦══════════════════════════════════════╣
║  anemiaguard-web ✅        ║  anemiaguard_mobile 🔄               ║
║  Next.js 15 App Router     ║  Flutter · Riverpod · Drift          ║
║  ADMIN · SUPERVISOR        ║  PROMOTOR · MEDICO                   ║
║  Cookie httpOnly JWT        ║  flutter_secure_storage JWT          ║
╚═══════════════════════════╩══════════════════════════════════════╝
                    │                     │
                    └─────────┬───────────┘
                              │ HTTPS / REST JSON
                              ▼
╔══════════════════════════════════════════════════════════════════╗
║                    NGINX :9090  (API Gateway)                    ║
║          Reverse proxy · Rate limiting · TLS termination         ║
╚═══════════════════════════╦══════════════════════════════════════╝
                            │
              ┌─────────────┴─────────────┐
              │                           │
              ▼                           ▼
╔═════════════════════╗    ╔══════════════════════════════════════╗
║  ms-auth :8082 ✅   ║    ║  ms-patient :8080 ✅                 ║
║  Spring Boot 3.3     ║    ║  Spring Boot 3.3 · Hexagonal         ║
║  ─────────────────   ║    ║  ────────────────────────────────    ║
║  JWT + Refresh token ║    ║  14 Use Cases · Outbox Pattern       ║
║  Bucket4j rate limit ║    ║  Redis Streams · Feign ACL           ║
║  RBAC @PreAuthorize  ║    ║  Circuit Breaker · Domain Events     ║
║  Audit log trigger   ║    ║  CQRS-lite · REQUIRES_NEW            ║
║  5 roles             ║    ║  ArchUnit · 65 tests                 ║
║  18 tests            ║    ╚═════════════════════╦════════════════╝
╚══════════════════════╝                          │
              │                                   │ Redis Streams
              │                    ┌──────────────┘
              │                    │  ia.jobs  →  ia.results
              │                    ▼
              │   ╔══════════════════════════════════════════════╗
              │   ║  ia-api :8000 (interno, no expuesto) ✅       ║
              │   ║  Python 3.11 · FastAPI                        ║
              │   ║  ──────────────────────────────────────────   ║
              │   ║  Qwen2.5-VL-7B (visión computacional)         ║
              │   ║  ChromaDB RAG + NTS-CRED                      ║
              │   ║  multilingual-e5-large (embeddings)           ║
              │   ║  asyncpg · XREADGROUP · DLQ handler           ║
              │   ╚══════════════════════════════════════════════╝
              │
              ▼
╔══════════════════════════════════════════════════════════════════╗
║                    INFRAESTRUCTURA                               ║
╠══════════════════╦══════════════════╦═══════════════════════════╣
║  PostgreSQL       ║  Redis 7          ║  Observabilidad           ║
║  ───────────────  ║  ─────────────── ║  ─────────────────────── ║
║  schema: auth     ║  ia.jobs          ║  Prometheus (métricas)    ║
║  schema: clinical ║  ia.results       ║  Grafana (dashboards)     ║
║  schema: ia       ║  ia.dlq (errores) ║  Loki (logs centralizados)║
║  schema: referrals║  XREADGROUP       ║  MDC requestId trazable   ║
╚══════════════════╩══════════════════╩═══════════════════════════╝
```

---

## 2. Arquitectura Hexagonal — ms-patient

Las dependencias fluyen **siempre hacia adentro**:  
`Infrastructure → Application → Domain` (nunca al revés)

```
╔══════════════════════════════════════════════════════════════════╗
║  INFRASTRUCTURE  (adaptadores — conoce el mundo externo)         ║
║                                                                  ║
║  @RestController     JpaRepository      JpaEntity               ║
║  IaServiceClient     IaServiceAdapter   FeignInterceptor         ║
║  OutboxPublisher     IaResultConsumer   IaRecordProcessor        ║
║  LocalFileStorageAdapter  RedisStreamPublisher                   ║
║  ReporteZonaQueryImpl (JdbcTemplate)   JwtAuthenticationFilter  ║
║                                                                  ║
║  Tecnologías: Spring MVC · JPA/Hibernate · Feign · Resilience4j ║
║               Spring Data Redis · Flyway · PostgreSQL            ║
╠══════════════════════════════════════════════════════════════════╣
║                         ↑ depende de                             ║
╠══════════════════════════════════════════════════════════════════╣
║  APPLICATION  (orquestación — conoce solo el dominio)            ║
║                                                                  ║
║  EmpadronarNinoUseCase      BuscarNinosUseCase                  ║
║  ConsultarHistorialUseCase  RegistrarVisitaUseCase              ║
║  CompletarVisitaUseCase     SincronizarBatchUseCase             ║
║  SyncItemService            SubirImagenUseCase                   ║
║  EncolarAnalisisIaUseCase   ConsultarResultadoIaUseCase         ║
║  CrearDerivacionUseCase     ConsultarDerivacionesUseCase        ║
║  AtenderDerivacionUseCase   ReporteZonaQueryImpl                ║
║                                                                  ║
║  Anotaciones: @Service · @Transactional · @EventListener        ║
║  Interfaces:  UseCase ports · RepositoryPort · ImageStorage      ║
╠══════════════════════════════════════════════════════════════════╣
║                         ↑ depende de                             ║
╠══════════════════════════════════════════════════════════════════╣
║  DOMAIN  (núcleo puro — cero dependencias de framework)          ║
║                                                                  ║
║  Entidades:    Child · Visit · Guardian · HouseholdData          ║
║                ConjunctivaImage · VisionAssessment               ║
║                RiskClassification · Referral                     ║
║                                                                  ║
║  Value Objects: PallorLevel (record con validación en compact   ║
║                 constructor) · PallorScore                       ║
║                                                                  ║
║  Enums:        RiskLevel (BAJO/MODERADO/ALTO)                   ║
║                Sex · VisitStatus · PallorLevel                   ║
║                                                                  ║
║  Domain Events: ChildEnrolledEvent · RiskClassifiedEvent        ║
║                                                                  ║
║  Port interfaces: ChildRepositoryPort · VisitRepositoryPort     ║
║                   ImageStorage · IaService                       ║
║                                                                  ║
║  Sin @Component · Sin JPA · Sin Spring                          ║
╚══════════════════════════════════════════════════════════════════╝
```

### Patrones arquitecturales activos

| Patrón | Componente | Propósito |
|---|---|---|
| **Outbox Pattern** | `CompletarVisitaUseCase` + `OutboxPublisher` | At-least-once delivery a Redis. El evento se escribe en la misma TX que el negocio |
| **Anti-Corruption Layer** | `IaServiceClient` + `IaServiceAdapter` | El dominio nunca conoce la estructura JSON de Python |
| **Circuit Breaker** | `IaServiceAdapter` + Resilience4j | Fallback graceful si Python no responde. Visit queda `PENDIENTE_IA` |
| **REQUIRES_NEW** | `SyncItemService` (bean separado) | Fallo en item N del batch sync no revierte items 1..N-1 |
| **Domain Events** | `RiskClassifiedEvent` → `@EventListener` | `CrearDerivacionUseCase` se dispara automáticamente al clasificar riesgo ALTO |
| **CQRS-lite** | `ReporteZonaQueryImpl` JdbcTemplate | SQL cross-schema clinical+ia, sin pasar por JPA |
| **Specification** | `ChildSpecs.search()` | Filtros dinámicos componibles sin if/else en el use case |
| **Factory Method** | `Child.empadronar()`, `Guardian.from()` | Creación encapsulada con invariantes de dominio |

---

## 3. Flujo completo: Captura → Análisis IA → Derivación

```
PROMOTOR (Mobile)
     │
     │ 1. Captura imagen conjuntiva (CameraScreen)
     │    Óvalo guía · detección luz + centrado · destello + háptico
     │
     ▼
POST /api/v1/visitas/{id}/imagen (multipart)
     │
     ▼
ms-patient — SubirImagenUseCase
     │ 2. Valida imagen · guarda bytes · LocalFileStorageAdapter
     │
     ▼
PUT /api/v1/visitas/{id}/completar
     │
     ▼
ms-patient — CompletarVisitaUseCase
     │ 3. Escribe OutboxEvent en clinical.outbox_events (misma TX)
     │    Visit.status = PENDIENTE_IA
     │
     ▼
OutboxPublisher @Scheduled (cada 1s)
     │ 4. Lee outbox_events pendientes
     │    XADD ia.jobs { visitId }
     │    Marca event = PUBLICADO
     │
     ▼
Redis Stream: ia.jobs
     │
     ▼
ia-api — JobConsumer (XREADGROUP)
     │ 5. Lee job · descarga imagen
     │
     ├──► Módulo image_quality
     │    6. PIL brightness · cv2 sharpness · Haar eye detection
     │       quality_score < 0.4 → rechaza · DLQ
     │
     ├──► Módulo vision (Qwen2.5-VL-7B)
     │    7. Prompt engineering + inferencia CUDA
     │       → pallor_level (NORMAL/LEVE/MODERADA/SEVERA)
     │       → pallor_score (0.0–1.0) · confidence_score
     │
     ├──► Módulo rag (ChromaDB + NTS-CRED)
     │    8. multilingual-e5-large embeddings
     │       → top-5 fragmentos normativos
     │       → LCEL pipeline → riesgo BAJO/MODERADO/ALTO
     │
     ├──► asyncpg
     │    9. INSERT ia.vision_assessments
     │       INSERT ia.risk_classifications
     │
     └──► ResultPublisher
          10. XADD ia.results { visitId, riskLevel, pallorLevel }
               │
               ▼
          Redis Stream: ia.results
               │
               ▼
          IaResultConsumer @Scheduled (cada 1s)
               │ 11. XREADGROUP → IaRecordProcessor @Transactional(REQUIRES_NEW)
               │     Visit.status = ANALIZADO
               │
               ├── si riskLevel = ALTO
               │   └──► publica RiskClassifiedEvent
               │         → @EventListener
               │         → CrearDerivacionUseCase
               │         → INSERT referrals (status = PENDIENTE)
               │
               ▼
          MÉDICO consulta
          GET /api/v1/derivaciones?status=PENDIENTE
          PUT /api/v1/derivaciones/{id}/atender
```

### Manejo de fallos

```
ia.jobs → fallo en ia-api
    │
    ├─ Reintento 1 (XREADGROUP NOACK)
    ├─ Reintento 2
    ├─ Reintento 3
    └─ XADD ia.dlq { visitId, error, attempts: 3 }
         → Log Loki · Alerta Grafana · Revisión manual

IaServiceAdapter (Java) → Python no responde
    └─ @CircuitBreaker fallback: visita queda PENDIENTE_IA
       Sin error visible al promotor. Reintento automático
       cuando el circuito se cierra.
```

---

## 4. Modelo de Datos

### Schema: `auth` (ms-auth)

```
users
├── id            UUID PK
├── email         VARCHAR UNIQUE
├── password_hash VARCHAR (bcrypt)
├── status        ENUM (ACTIVE, INACTIVE, PENDING_APPROVAL)
└── created_at    TIMESTAMP

roles                     user_roles
├── id   UUID PK          ├── user_id → users.id
└── name VARCHAR          └── role_id → roles.id

refresh_tokens            jti_blacklist
├── jti       VARCHAR PK  ├── jti       VARCHAR PK
├── user_id               └── revoked_at TIMESTAMP
├── expires_at
└── revoked   BOOLEAN

audit_logs (append-only trigger — inmutable)
├── id        UUID PK
├── user_id   → users.id
├── action    VARCHAR
├── target_id VARCHAR
└── timestamp TIMESTAMP
```

### Schema: `clinical` (ms-patient)

```
children
├── id          UUID PK
├── first_name  VARCHAR
├── last_name   VARCHAR
├── birth_date  DATE        ← @ValidBirthDate (180–1080 días)
├── sex         ENUM (M, F)
├── zone        VARCHAR
└── promotor_id → auth.users.id

guardians                      household_data
├── id           UUID PK       ├── id           UUID PK
├── child_id  → children.id    ├── child_id  → children.id
├── name         VARCHAR       ├── housing_type VARCHAR
├── dni          VARCHAR       ├── water_access VARCHAR
└── relationship VARCHAR       └── sanitation   VARCHAR

visits
├── id          UUID PK
├── child_id    → children.id
├── promotor_id → auth.users.id
├── weight_kg   DECIMAL
├── height_cm   DECIMAL
├── status      ENUM (PENDIENTE, PENDIENTE_IA, ANALIZADO)
└── sync_uuid   UUID UNIQUE    ← idempotencia offline

conjunctiva_images
├── id            UUID PK
├── visit_id   → visits.id
├── file_path     VARCHAR
├── file_hash     VARCHAR (SHA-256)
└── quality_score DECIMAL

outbox_events (Outbox Pattern)
├── id        UUID PK
├── visit_id  → visits.id
├── payload   JSONB
├── status    ENUM (PENDIENTE, PUBLICADO)
└── created_at TIMESTAMP
```

### Schema: `ia` (escribe ia-api, lee ms-patient)

```
vision_assessments
├── id               UUID PK
├── visit_id      → clinical.visits.id
├── pallor_level     ENUM (NORMAL, LEVE, MODERADA, SEVERA)
├── pallor_score     DECIMAL (0.0–1.0)
├── confidence_score DECIMAL (0.0–1.0)
├── model_version    VARCHAR
└── analyzed_at      TIMESTAMP

risk_classifications
├── id                   UUID PK
├── visit_id          → clinical.visits.id
├── risk_level           ENUM (BAJO, MODERADO, ALTO)
├── normative_fragments  JSONB   ← top-5 chunks NTS-CRED
└── classified_at        TIMESTAMP
```

### Schema: `referrals` (ms-patient)

```
referrals
├── id           UUID PK
├── child_id  → clinical.children.id
├── visit_id  → clinical.visits.id
├── risk_level   ENUM (ALTO)
├── centro_salud VARCHAR
├── status       ENUM (PENDIENTE, ATENDIDO)
├── created_at   TIMESTAMP
└── attended_at  TIMESTAMP nullable
```

### Redis Streams

```
ia.jobs     { visitId: "uuid-xxx" }
            Producer: OutboxPublisher (Java)
            Consumer: JobConsumer (Python) XREADGROUP

ia.results  { visitId, riskLevel, pallorLevel }
            Producer: ResultPublisher (Python)
            Consumer: IaResultConsumer (Java) XREADGROUP

ia.dlq      { visitId, error, attempts: 3 }
            Jobs fallidos tras 3 reintentos
            Revisión manual + alerta Grafana
```

---

## 5. App Móvil — Flutter Architecture

```
anemiaguard_mobile/
├── lib/
│   ├── core/
│   │   ├── theme/          AppColors · AppTheme · CameraTheme
│   │   ├── network/        ApiClient (Dio) · JwtInterceptor (401 auto-refresh)
│   │   ├── storage/        AppDatabase (Drift) · VisitDao · AuthStorage
│   │   ├── auth/           AuthState · AuthNotifier (StateNotifier)
│   │   ├── router/         GoRouter · redirect guard (token + rol)
│   │   └── connectivity/   ConnectivityPlus · SyncService
│   ├── features/
│   │   ├── auth/           Login · Register (3 pasos) · OTP · ForgotPassword
│   │   ├── camera/         CameraScreen · ViewfinderPainter · GlassButton ✅
│   │   ├── children/       ChildrenScreen · NewChildScreen
│   │   ├── visits/         NewVisitScreen · VisitDetailScreen
│   │   ├── referrals/      ReferralsScreen · AttendReferralSheet
│   │   ├── home/           PromoHomeScreen · MedicoHomeScreen
│   │   ├── sync/           SyncScreen · SyncNotifier
│   │   └── profile/        ProfileScreen
│   └── shared/
│       ├── widgets/        RiskBadge · KpiCard · VisitCard
│       ├── models/         DTOs Freezed + json_serializable
│       └── utils/          DateFormatter · Validators · Extensions
└── test/
    ├── core/               auth_provider_test.dart
    └── features/auth/      login · register · verify_email notifier tests
```

### Decisiones de arquitectura mobile

| Decisión | Elección | Razón |
|---|---|---|
| Un APK para ambos roles | Vistas condicionales por rol | Mismo binario, menor mantenimiento |
| Online-first + offline fallback | Drift SQLite como caché | Promotores pierden señal en campo |
| `syncUuid` UUIDv4 en cliente | Garantía de idempotencia | Evita duplicados en batch sync |
| GoRouter redirect | Guard por token + rol | Auth flow automático sin boilerplate |
| Riverpod `autoDispose` | Notifiers por pantalla | Memoria liberada al salir de la pantalla |

### Flujo offline

```
Sin internet:
Promotor registra visita → Drift guarda local
                            { syncUuid: UUIDv4, isSynced: false }

Recupera conexión:
ConnectivityPlus detecta → SyncService.push()
  VisitDao.findUnsyncedVisits()
  → POST /api/v1/visitas/sync [ { ...visita, syncUuid } ]
  → Backend REQUIRES_NEW por item (fallo aislado)
  → VisitDao.markSynced(id) para cada confirmado
```

---

## 6. Endpoints REST — Resumen

### ms-auth (:8082)

| Método | Endpoint | Roles |
|---|---|---|
| POST | `/api/v1/auth/login` | Público |
| POST | `/api/v1/auth/refresh` | Público |
| POST | `/api/v1/auth/logout` | Autenticado |
| GET/POST/PUT/DELETE | `/api/v1/admin/users/**` | ADMIN |
| POST | `/api/v1/admin/users/{id}/roles` | ADMIN |

### ms-patient (:8080)

| Método | Endpoint | Roles |
|---|---|---|
| POST | `/api/v1/ninos` | PROMOTOR, ADMIN |
| GET | `/api/v1/ninos` | Todos |
| GET | `/api/v1/ninos/{id}/historial` | Todos |
| POST | `/api/v1/visitas` | PROMOTOR |
| PUT | `/api/v1/visitas/{id}/completar` | PROMOTOR |
| GET | `/api/v1/visitas/{id}/resultado` | Todos |
| POST | `/api/v1/visitas/{id}/imagen` | PROMOTOR |
| POST | `/api/v1/visitas/sync` | PROMOTOR |
| GET | `/api/v1/derivaciones` | MEDICO, ADMIN, SUPERVISOR |
| PUT | `/api/v1/derivaciones/{id}/atender` | MEDICO, ADMIN |
| GET | `/api/v1/reportes/zona` | ADMIN, SUPERVISOR |

### ia-api (:8000, interno)

| Método | Endpoint | Auth |
|---|---|---|
| POST | `/ia/imagen/validar` | `X-Internal-Key` header |
| GET | `/ia/health` | Público |

---

## 7. Resumen de estado

| Componente | Tests | Estado |
|---|---|---|
| ms-auth (Java) | 18 | ✅ Completo |
| ms-patient (Java) | 65 + ArchUnit | ✅ Completo |
| ia-api (Python) | Unit + Integration | ✅ Completo |
| anemiaguard-web (Next.js) | Build OK | ✅ Completo |
| anemiaguard_mobile (Flutter) | En progreso | 🔄 Sprint 1/4 |

**Total historias de usuario:** 31 (27 completas · 4 en progreso mobile)  
**Total criterios de aceptación:** 38 (33 verificados · 5 en progreso)  
**Total tareas técnicas:** 78 (68 completas · 10 Sprint 1 mobile en curso)

---

*AnemiaguardV2 · Arquitectura del Sistema · 2026-06-01 · DESCO — UPC 2026*
