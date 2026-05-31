# AnemiaGuard v2 — Estado del Sistema al Cierre de Sprint 1

**Fecha de corte:** 2026-05-30  
**Versión del sistema:** Sprint 1  
**Repositorio raíz:** `X:\JAVA 2026\Proyectos\`

---

## 1. Resumen ejecutivo

AnemiaGuard v2 es una plataforma digital de tamizaje pediátrico de anemia orientada a entornos comunitarios de baja conectividad. El sistema apoya a promotores de salud en campo para registrar niños de 6 a 36 meses, capturar datos clínicos y de conjuntiva ocular, y recibir una clasificación de riesgo asistida por inteligencia artificial.

**Actores principales:**

| Actor | Descripción |
|---|---|
| PROMOTOR | Promotor comunitario en campo. Registra niños, realiza visitas y captura imágenes. |
| MEDICO | Personal de salud. Consulta historiales y resultados. |
| SUPERVISOR | Supervisores DESCO. Accede a reportes agregados por zona. |
| ADMIN | Administrador del sistema. Gestiona usuarios y roles. |
| READONLY | Auditor o consultor con acceso de solo lectura. |

La arquitectura es de microservicios: dos servicios Java más un worker Python (no incluido en el scope del Sprint 1 Java), con un gateway Nginx como punto de entrada único. Al cierre de Sprint 1, el backend Java está completo y funcional de extremo a extremo si el servicio Python de IA está disponible.

---

## 2. Arquitectura general

### Descripción de componentes

| Componente | Puerto externo | Puerto interno | Tecnología |
|---|---|---|---|
| Nginx (gateway) | 9090 | 80 | nginx:1.27-alpine |
| ms-anemiaguard | 8080 | 8080 | Spring Boot 3.x, Java 17 |
| ms-patient | 8081 | 8081 | Spring Boot 3.x, Java 17 |
| PostgreSQL | 5432 | 5432 | postgres:16-alpine |
| Redis | 6379 | 6379 | redis:7-alpine |
| Python IA service | (no expuesto) | 8000 | FastAPI (scope separado) |
| Prometheus | 9091 | 9090 | prom/prometheus:v2.52.0 |
| Loki | 3100 | 3100 | grafana/loki:3.0.0 |
| Promtail | — | — | grafana/promtail:3.0.0 |
| Grafana | 3000 | 3000 | grafana/grafana:11.0.0 |

### Diagrama ASCII

```
                          ┌──────────────────────────────────────────────────────────┐
                          │                    CLIENTE EXTERNO                       │
                          │        (App móvil, navegador, cURL, Postman)             │
                          └────────────────────────┬─────────────────────────────────┘
                                                   │ :9090
                          ┌────────────────────────▼─────────────────────────────────┐
                          │                   NGINX GATEWAY                          │
                          │               nginx:1.27-alpine / :80                   │
                          │  /api/v1/auth/  → ms-anemiaguard:8080                    │
                          │  /api/v1/admin/ → ms-anemiaguard:8080                    │
                          │  /api/v1/ninos/ → ms-patient:8081                       │
                          │  /api/v1/visitas/ → ms-patient:8081                     │
                          │  /ia/           → 404 (no expuesto)                     │
                          │  /health        → 200 OK (healthcheck)                  │
                          └───────┬─────────────────────────┬────────────────────────┘
                                  │                         │
              ┌───────────────────▼──────────┐  ┌──────────▼───────────────────────┐
              │      ms-anemiaguard :8080      │  │       ms-patient :8081           │
              │   Auth & Gestión de Usuarios  │  │  Datos Clínicos + Integración IA │
              │                              │  │                                  │
              │  JWT access + refresh tokens │  │  Niños, Visitas, Imágenes        │
              │  RBAC (5 roles)              │  │  Outbox → Redis → Python IA      │
              │  Rate limiting login (5/15m) │  │  Sync offline, Reportes          │
              │  Audit log inmutable         │  │  Circuit Breaker (Resilience4j)  │
              └───────────┬──────────────────┘  └──────────┬───────────────────────┘
                          │                                 │
                          └────────────┬────────────────────┘
                                       │
              ┌────────────────────────▼──────────────────────────────────────────┐
              │                   PostgreSQL :5432 — DB: anemiaguard               │
              │  ┌──────────────┐  ┌──────────────────┐  ┌──────────────────────┐ │
              │  │ schema: auth │  │ schema: clinical │  │    schema: ia        │ │
              │  │  users       │  │  children        │  │  conjunctiva_images  │ │
              │  │  roles       │  │  guardians       │  │  vision_assessments  │ │
              │  │  user_roles  │  │  household_data  │  │  risk_classifications│ │
              │  │  audit_logs  │  │  visits          │  │  referrals           │ │
              │  │  token_bl.   │  │  nutritional_data│  │                      │ │
              │  │              │  │  outbox_events   │  │  Owner: python_ia    │ │
              │  │  Owner:      │  │                  │  │  Reader: java_app    │ │
              │  │  java_app    │  │  Owner: java_app │  └──────────────────────┘ │
              │  └──────────────┘  └──────────────────┘                           │
              └───────────────────────────────────────────────────────────────────┘
                                       │
              ┌────────────────────────▼──────────────────────────────────────────┐
              │                     Redis :6379                                   │
              │   Stream ia.jobs     → jobs pendientes para Python IA             │
              │   Stream ia.results  → resultados desde Python IA                 │
              │   Consumer Group: java-consumers / Consumer: ms-patient-1         │
              └──────────────────────────────────────┬────────────────────────────┘
                                                     │
              ┌──────────────────────────────────────▼────────────────────────────┐
              │       Python IA Service :8000 (scope separado — no en Sprint 1)   │
              │  Lee ia.jobs → analiza conjuntiva → publica ia.results            │
              │  Acceso directo a DB: schema ia (owner) + clinical (reader)       │
              └───────────────────────────────────────────────────────────────────┘

              ┌───────────────────────────────────────────────────────────────────┐
              │                    OBSERVABILIDAD                                 │
              │  Promtail (recolecta logs Docker) → Loki :3100                   │
              │  Spring Actuator /metrics → Prometheus :9091                     │
              │  Loki + Prometheus → Grafana :3000                               │
              │  MDC request_id propagado en todos los logs Java                 │
              └───────────────────────────────────────────────────────────────────┘
```

### Decisiones de diseño clave

- **Nginx en lugar de Spring Cloud Gateway:** eliminación de JVM adicional y overhead de GC. Nginx maneja el enrutamiento y propaga `X-Request-Id` de forma nativa.
- **Una sola instancia de PostgreSQL, tres schemas:** aislamiento lógico con usuarios de base de datos separados (`java_app`, `python_ia`). Los grants en Flyway garantizan que cada usuario solo accede a lo que necesita.
- **IA service no expuesto externamente:** el location `/ia/` devuelve 404 en Nginx. ms-patient llama al servicio Python directamente vía Feign en la red interna Docker.

---

## 3. Funcionalidades implementadas

### ms-anemiaguard — Endpoints disponibles

**Base URL (a través del gateway):** `http://localhost:9090`

| Método | Ruta | Auth requerida | Roles | Descripción |
|---|---|---|---|---|
| `POST` | `/api/v1/auth/login` | No | Público | Login con email/password. Retorna JWT access token (8h) + refresh token (7d). Rate limit: 5 intentos / 15 min por IP. |
| `POST` | `/api/v1/auth/refresh` | No (refresh token) | Público | Renueva el par de tokens. Invalida el refresh token usado (previene replay). |
| `POST` | `/api/v1/auth/logout` | Si (Bearer) | Cualquier usuario autenticado | Revoca el access token agregándolo a `token_blacklist`. |
| `GET` | `/api/v1/admin/users` | Si | ADMIN | Lista paginada de usuarios (20 por página, orden por `created_at` DESC). |
| `GET` | `/api/v1/admin/users/{id}` | Si | ADMIN | Obtiene un usuario por UUID. |
| `POST` | `/api/v1/admin/users` | Si | ADMIN | Crea un nuevo usuario. Requiere email, password, fullName. |
| `PUT` | `/api/v1/admin/users/{id}` | Si | ADMIN | Actualiza datos de usuario (fullName, phone, isActive). |
| `DELETE` | `/api/v1/admin/users/{id}` | Si | ADMIN | Elimina un usuario. |
| `POST` | `/api/v1/admin/users/{id}/roles` | Si | ADMIN | Asigna lista de roles a un usuario (reemplaza los roles existentes). |

**Notas ms-anemiaguard:**
- Los tokens JWT incluyen el `userId` como `subject` y la lista de `roles` como claim.
- El logout es por lista negra en base de datos (no por invalidación de estado en Redis — decisión consciente de Sprint 1).
- El `AuditInterceptor` registra en `auth.audit_logs` cada acción autenticada. La tabla es inmutable a nivel de base de datos (trigger `trg_audit_immutable`).

### ms-patient — Endpoints disponibles

**Base URL (a través del gateway):** `http://localhost:9090`

| Método | Ruta | Auth requerida | Roles | Descripción |
|---|---|---|---|---|
| `POST` | `/api/v1/ninos` | Si | PROMOTOR, ADMIN | Empadrona un niño. Crea child + guardians opcionales + household_data opcional. Publica `ChildEnrolledEvent`. |
| `GET` | `/api/v1/ninos` | Si | Todos | Búsqueda paginada con filtros `search`, `zona`, `district`. Los PROMOTOR solo ven sus propios niños (row-level RBAC via JPA Specification). |
| `GET` | `/api/v1/ninos/{id}/historial` | Si | PROMOTOR, MEDICO, SUPERVISOR, ADMIN | Lista todas las visitas de un niño ordenadas por fecha. |
| `POST` | `/api/v1/visitas` | Si | PROMOTOR | Registra una visita en estado `PENDIENTE`. |
| `PUT` | `/api/v1/visitas/{id}/completar` | Si | PROMOTOR | Completa una visita: guarda peso/talla/notas, cambia estado a `PENDIENTE_IA`, persiste `OutboxEvent`. |
| `GET` | `/api/v1/visitas/nino/{childId}` | Si | PROMOTOR, MEDICO, SUPERVISOR, ADMIN | Lista visitas de un niño (historial alternativo por childId). |
| `POST` | `/api/v1/visitas/sync` | Si | PROMOTOR | Sincronización batch offline. Acepta N items, retorna HTTP 207 con conteo de éxitos/errores. Tolerante a fallos parciales. |
| `POST` | `/api/v1/visitas/{id}/imagen` | Si | PROMOTOR | Sube referencia a imagen de conjuntiva. Llama sincrónicamente a Python IA para validación de calidad (con Circuit Breaker). Encola análisis asíncrono vía Outbox. |
| `GET` | `/api/v1/reportes/zona` | Si | ADMIN, SUPERVISOR | Reporte agregado por zona: total visitas, con clasificación IA, riesgo alto. Params: `desde`, `hasta` (ISO date), `zona` (opcional). |

---

## 4. Flujos implementados

### 4.1 Flujo de registro de niño (empadronamiento)

```
PROMOTOR                    ms-patient                           PostgreSQL
   │                            │                                    │
   │── POST /api/v1/auth/login ─►│ (ms-anemiaguard devuelve JWT)       │
   │                            │                                    │
   │── POST /api/v1/ninos ──────►│                                    │
   │   {firstName, lastName,    │── INSERT clinical.children ────────►│
   │    birthDate, sex,         │── INSERT clinical.guardians ───────►│ (si hay guardians)
   │    guardians[], household} │── INSERT clinical.household_data ──►│ (si hay household)
   │                            │                                    │
   │                            │── publishEvent(ChildEnrolledEvent) │
   │                            │   [Spring ApplicationEventPublisher]│
   │                            │                                    │
   │◄── 201 Created {childDTO} ─│                                    │
```

El `ChildEnrolledEvent` es un evento de dominio interno (Spring `@EventListener`). En Sprint 1 no hay suscriptor registrado — la infraestructura está lista para cuando se requiera notificación o telemetría de empadronamiento.

### 4.2 Flujo de visita completa con análisis IA asíncrono

```
PROMOTOR          ms-patient                  PostgreSQL    Redis        Python IA
   │                  │                          │            │              │
   │── POST /visitas ─►│── INSERT visits ─────────►│            │              │
   │◄── 201 VisitResp ─│   (status=PENDIENTE)      │            │              │
   │                  │                          │            │              │
   │── POST /visitas/{id}/imagen ─────────────────►│            │              │
   │                  │── INSERT conjunctiva_images►│            │              │
   │                  │── Feign POST /ia/validate ──────────────────────────►│
   │                  │◄── {valid, score} ──────────────────────────────────│
   │                  │   [CircuitBreaker: si falla → ImagenValidacionResult.enPendiente()]
   │◄── 201 {imageId} ─│                          │            │              │
   │                  │                          │            │              │
   │── PUT /visitas/{id}/completar ───────────────►│            │              │
   │   {weightKg, heightCm, notes}               │            │              │
   │                  │── UPDATE visits status=PENDIENTE_IA ──►│            │
   │                  │── INSERT clinical.outbox_events ───────►│            │
   │◄── 204 No Content─│                          │            │              │
   │                  │                          │            │              │
   │            [OutboxPublisher @Scheduled 1s]   │            │              │
   │                  │── SELECT unpublished outbox_events ────►│            │
   │                  │── XADD ia.jobs {visitId, childId} ─────────────────►│ (stream)
   │                  │── UPDATE outbox_events.published_at ───►│            │
   │                  │                          │            │              │
   │            [Python IA worker - scope separado]│            │              │
   │                  │                          │            │◄── XREADGROUP │
   │                  │                          │            │    ia.jobs    │
   │                  │                          │◄───────────────────────────│ analiza imagen
   │                  │                          │            │── XADD ia.results {visitId, riskLevel}
   │                  │                          │            │              │
   │            [IaResultConsumer @Scheduled 1s] │            │              │
   │                  │── XREADGROUP ia.results ─────────────►│              │
   │                  │── UPDATE visits status=COMPLETADO ────►│              │
   │                  │── publishEvent(RiskClassifiedEvent)    │              │
   │                  │   [si riskLevel == ALTO]               │              │
   │                  │── XACK ia.results ───────────────────►│              │
   │                  │                          │            │              │
   │            [CrearDerivacionUseCase @EventListener]        │              │
   │                  │── INSERT ia.referrals ─────────────────►│              │
```

### 4.3 Flujo de sincronización offline

```
PROMOTOR (reconectado)       ms-patient                        PostgreSQL
   │                              │                                │
   │── POST /api/v1/visitas/sync ─►│                                │
   │   {items: [{syncUuid,        │                                │
   │    childId, visitDate,       │  Para cada item:               │
   │    weightKg, heightCm...}]}  │── existsBySyncUuid? ──────────►│
   │                              │   Si existe: SyncError(DUPLICATE)
   │                              │   Si no:                       │
   │                              │── INSERT visits                │
   │                              │   (Propagation.REQUIRES_NEW)  │
   │                              │   Un fallo no cancela los demás│
   │◄── 207 Multi-Status ─────────│                                │
   │    {created: N, errors: [...]}│                               │
```

El `syncUuid` (UUID generado en el dispositivo offline) funciona como clave de idempotencia. Si el mismo item llega dos veces, se rechaza con error `DUPLICATE` sin fallar toda la operación.

### 4.4 Flujo de reporte por zona

```
SUPERVISOR/ADMIN              ms-patient                        PostgreSQL
   │                              │                                │
   │── GET /reportes/zona?desde=  │                                │
   │   2026-01-01&hasta=2026-05-31│                                │
   │   &zona=Lima                 │── JdbcTemplate cross-schema ──►│
   │                              │   SELECT v.zone,              │
   │                              │     COUNT(v.id),              │
   │                              │     COUNT(rc.id),             │
   │                              │     SUM(CASE WHEN             │
   │                              │     rc.risk_level='ALTO')     │
   │                              │   FROM clinical.visits v      │
   │                              │   LEFT JOIN ia.risk_classif.. │
   │                              │   WHERE v.visit_date BETWEEN  │
   │                              │   GROUP BY v.zone             │
   │◄── 200 [{zone, totalVisitas, │                                │
   │   conClasificacion,          │                                │
   │   riesgoAlto}]               │                                │
```

---

## 5. Roles y permisos

| Rol | Empadronar niños | Ver niños | Historial visitas | Registrar visitas | Completar visitas | Sync offline | Subir imágenes | Ver reportes zona | Gestionar usuarios |
|---|---|---|---|---|---|---|---|---|---|
| PROMOTOR | Si (solo propios) | Si (solo propios) | Si | Si | Si | Si | Si | No | No |
| MEDICO | No | Si (todos) | Si | No | No | No | No | No | No |
| SUPERVISOR | No | Si (todos) | Si | No | No | No | No | Si | No |
| ADMIN | Si (todos) | Si (todos) | Si | No | No | No | No | Si | Si |
| READONLY | No | Si (todos) | No | No | No | No | No | No | No |

**RBAC row-level para PROMOTOR:** `BuscarNinosUseCase` extrae el `promotorId` del JWT y lo pasa como filtro a `ChildSpecs.search()`. Un PROMOTOR nunca puede ver niños registrados por otro promotor.

---

## 6. Modelo de datos

### Schema: auth

Gestionado por **ms-anemiaguard** (Flyway V001). Usuario de runtime: `java_app`.

| Tabla | Descripción |
|---|---|
| `auth.users` | Usuarios del sistema. Campos: `id (UUID)`, `email`, `password_hash` (bcrypt 60 chars), `full_name`, `phone`, `is_active`, `created_at`, `updated_at`. |
| `auth.roles` | Catálogo de roles: ADMIN, SUPERVISOR, PROMOTOR, MEDICO, READONLY. Campo `id (serial)` + `name` + `description`. |
| `auth.user_roles` | Relación M:N entre users y roles. Incluye `assigned_at` y `assigned_by` para trazabilidad. Constraint `UNIQUE(user_id, role_id)`. |
| `auth.audit_logs` | Log inmutable de acciones. Campos: `user_id`, `action`, `resource`, `ip_address`, `payload_hash`. Protegido por trigger de base de datos que rechaza UPDATE y DELETE. |
| `auth.token_blacklist` | Tokens revocados. Indexado por `token_jti`. Usado para logout y prevención de replay en refresh. |

### Schema: clinical

Gestionado por **ms-patient** (Flyway V002). Usuario de runtime: `java_app`.

| Tabla | Descripción |
|---|---|
| `clinical.children` | Niños empadronados. Campos clave: `id (UUID)`, `codigo_nino` (generado, único), `first_name`, `last_name`, `birth_date` (constraint: 180-1080 días antes de hoy), `sex (M/F)`, `district`, `zone`, `promotor_id`, `consent_given`. |
| `clinical.guardians` | Guardianes del niño. Relación N:1 con children. Campos: `full_name`, `relationship` (madre/padre/abuela/abuelo/tio/otro), `phone`, `education_level`. |
| `clinical.household_data` | Condiciones del hogar. Relación 1:1 con children. Campos: `has_safe_water`, `has_sanitation`, `housing_type`, `family_size`. |
| `clinical.visits` | Visitas de campo. Estados: `PENDIENTE → PENDIENTE_IA → COMPLETADO`. Campos: `weight_kg`, `height_cm`, `notes`, `is_synced`, `sync_uuid` (idempotencia offline). |
| `clinical.nutritional_data` | Datos nutricionales por visita: suplementación de hierro, alimentación complementaria, diarrea últimas 2 semanas, parasitosis. |
| `clinical.outbox_events` | Tabla Outbox para garantía de entrega. Campos: `aggregate_type`, `aggregate_id`, `event_type`, `payload (JSONB)`, `created_at`, `published_at`. Índice parcial en registros no publicados. |

### Schema: ia

Creado por **ms-patient** (Flyway V003), en producción gestionado por Python IA (Alembic). Usuario propietario: `python_ia`. `java_app` tiene permisos de lectura.

| Tabla | Descripción |
|---|---|
| `ia.conjunctiva_images` | Imágenes subidas. Campos: `visit_id`, `filename_hash` (SHA único), `storage_path`, `capture_quality_score (0-1)`, `is_valid`. |
| `ia.vision_assessments` | Resultado de análisis visual de la IA. Campos: `pallor_score`, `pallor_level` (normal/leve/moderado/severo), `confidence_score`, `description`, `model_version`. |
| `ia.risk_classifications` | Clasificación de riesgo por visita. Campos: `risk_level` (bajo/moderado/alto), `determinant_factors (JSONB)`, `justification_text`, `normative_fragments (JSONB)`, `recommended_action`, `model_version`. Índices GIN en los campos JSONB. |
| `ia.referrals` | Derivaciones automáticas generadas cuando `risk_level = ALTO`. Campos: `visit_id`, `classification_id`, `referred_by_id`, `health_center`, `referral_reason`, `status` (PENDIENTE/ATENDIDO/CANCELADO), `referred_at`, `attended_at`. |

---

## 7. Patrones técnicos implementados

### Hexagonal pragmático (JPA en dominio — tradeoff explícito)

Las entidades de dominio (`Child`, `Visit`, `Referral`, etc.) llevan anotaciones JPA directamente. Es una decisión pragmática para un proyecto pequeño donde los beneficios de separar entidades JPA de objetos de dominio puros no justifican la duplicación de código. El tradeoff está documentado: si la complejidad crece, el paso natural es crear `*JpaEntity` separadas y adaptadores.

### Outbox Pattern

Garantiza entrega al menos una vez hacia Redis. Cuando `CompletarVisitaUseCase` o `EncolarAnalisisIaUseCase` persisten una visita, también insertan un `OutboxEvent` en la misma transacción. `OutboxPublisher` (schedulado cada segundo) lee eventos no publicados y los envía al stream `ia.jobs`. Si el publisher falla, el evento permanece en la tabla y se reintenta en el siguiente ciclo.

### REQUIRES_NEW (aislamiento de transacciones por ítem)

`SyncItemService.processItem()` usa `Propagation.REQUIRES_NEW`. Cada ítem del batch de sync offline corre en su propia transacción independiente. Un fallo en el ítem N no revierte los ítems 1 a N-1 ya confirmados. El resultado es un HTTP 207 con conteo exacto de éxitos y descripción de errores.

### Anti-Corruption Layer (ACL) via Feign + IaServiceAdapter

La interfaz `IaService` en el paquete `application.port` define el contrato desde el punto de vista del dominio Java. `IaServiceAdapter` (en infrastructure) implementa ese contrato traduciendo hacia/desde los DTOs externos del servicio Python (`IaImagenRequestExterno`, `IaImagenResponseExterno`). El dominio nunca ve los tipos del servicio externo.

### Circuit Breaker (Resilience4j)

`IaServiceAdapter.validarImagen()` está decorado con `@CircuitBreaker(name = "iaService", fallbackMethod = "fallbackValidar")`. Configuración: ventana deslizante de 10 llamadas, umbral de fallo del 50%, espera en estado abierto de 10 segundos. El fallback retorna `ImagenValidacionResult.enPendiente()` para que el flujo continúe aunque la IA no esté disponible.

### CQRS-lite (JdbcTemplate para reporting)

`ReporteZonaQueryImpl` implementa la interfaz `ReporteZonaQuery` usando directamente `JdbcTemplate` con una consulta SQL cross-schema (`clinical.visits LEFT JOIN ia.risk_classifications`). Esta separación evita contaminar el modelo JPA con queries de agregación y permite optimizar la lectura de reportes de forma independiente al modelo de escritura.

### Domain Events (Spring ApplicationEventPublisher)

`EmpadronarNinoUseCase` publica `ChildEnrolledEvent`. `IaRecordProcessor` publica `RiskClassifiedEvent` cuando llega un resultado de IA con riesgo ALTO. `CrearDerivacionUseCase` escucha `RiskClassifiedEvent` con `@EventListener` y crea la derivación automáticamente. El desacoplamiento permite agregar nuevos suscriptores sin modificar el publicador.

### Consumer Groups Redis Streams

`IaResultConsumer` usa `XREADGROUP` con el grupo `java-consumers` y consumidor `ms-patient-1`. El `XACK` se emite solo después de que `IaRecordProcessor.processRecord()` completa exitosamente. Si la transacción falla, el mensaje queda en estado `pending` y puede ser reclamado por otro consumidor o reintentado. La creación del grupo es idempotente (maneja la excepción si ya existe).

### Rate Limiting (Bucket4j + Caffeine)

`RateLimitingFilter` en ms-anemiaguard aplica rate limiting solo al endpoint `/api/v1/auth/login`: máximo 5 intentos por IP cada 15 minutos. Implementado con Bucket4j (token bucket) y cache Caffeine por IP. Responde HTTP 429 con header `Retry-After`.

### MDC Request ID

`MdcRequestIdFilter` en ms-patient (orden `HIGHEST_PRECEDENCE`) propaga el `X-Request-Id` del header entrante (o genera uno nuevo) al MDC de SLF4J. Nginx también propaga este header. Resultado: todos los logs de una misma request tienen el mismo `request_id`, lo que permite correlacionar trazas en Grafana/Loki.

---

## 8. Alcance actual vs. funcionalidad completa

### Lo que FUNCIONA en Sprint 1 (end-to-end posible)

- **Auth completo:** login, refresh con prevención de replay, logout con lista negra, RBAC con 5 roles, rate limiting en login, audit log inmutable.
- **CRUD de niños con RBAC row-level:** empadronamiento con guardianes y datos de hogar, búsqueda paginada con filtros, historial por niño.
- **Registro y compleción de visitas:** estados `PENDIENTE → PENDIENTE_IA → COMPLETADO`, validación de transiciones.
- **Upload de imágenes con validación IA síncrona:** SubirImagenUseCase llama a Python IA via Feign, guarda resultado de calidad; si Python IA está caído, circuit breaker retorna estado pendiente sin fallar.
- **Análisis asíncrono via Redis Streams:** OutboxPublisher detecta eventos pendientes y los publica a `ia.jobs`; IaResultConsumer lee `ia.results` y actualiza el estado de la visita.
- **Derivaciones automáticas:** cuando `riskLevel = ALTO`, `CrearDerivacionUseCase` crea una `Referral` en estado `PENDIENTE` automáticamente.
- **Sync offline de visitas:** batch con tolerancia a fallos parciales, idempotencia por `syncUuid`.
- **Reportes agregados por zona:** cross-schema SQL con filtros de fecha y zona.
- **Observabilidad:** logs con `request_id` correlacionado en todos los servicios, métricas Prometheus en Actuator, stack Loki+Promtail+Grafana levantado.
- **Infraestructura completa:** docker-compose con healthchecks encadenados, Flyway con usuarios de BD segregados, variables de entorno externalizadas.

### Lo que FALTA para producción (no en Sprint 1)

| Pendiente | Impacto | Notas |
|---|---|---|
| ImageStorage real (S3/MinIO) | Alto | Actualmente el cliente envía directamente `storagePath` como string. En producción se necesita carga de binarios. |
| Python IA service | Alto | Fuera del scope Java. Sin este servicio, las visitas quedan en estado `PENDIENTE_IA` indefinidamente. |
| `IaResultConsumerTest` con TestContainers Redis | Medio | Test de integración pendiente. El código de producción funciona pero la cobertura del consumer no está validada con Redis real. |
| Multi-instance rate limiting | Medio | `RateLimitingFilter` usa cache Caffeine en memoria. En despliegue multi-instancia, el límite no se comparte. Requiere Bucket4j `ProxyManager` con Redis. |
| Notificaciones SMS/email en derivaciones | Bajo-Medio | `CrearDerivacionUseCase` crea la derivación pero no notifica al médico ni al promotor. |
| Dashboard Grafana preconfigurado | Bajo | El stack está levantado pero las queries de los dashboards no están predefinidas. |
| Seed de usuario admin | Bajo | V001 inserta los roles pero no un usuario administrador inicial. Requiere un V002 de datos o script separado. |
| Frontend / app móvil de campo | N/A | Fuera del scope de este repositorio. |

---

## 9. Cómo levantar el sistema localmente

### Prerequisitos

- Docker Desktop instalado y corriendo
- Al menos 4 GB de RAM disponibles para Docker
- Puertos libres: 9090, 8080, 8081, 5432, 6379, 3000, 3100, 9091

### Pasos

```bash
# 1. Ir al directorio raíz del proyecto
cd "X:\JAVA 2026\Proyectos"

# 2. Copiar variables de entorno
cp .env.example .env.local

# 3. Editar .env.local — mínimo obligatorio:
#    JWT_SECRET=<string aleatorio de al menos 32 caracteres>
#    DB_PASS=<password seguro para PostgreSQL>
#    REDIS_PASS=<password para Redis>
#    IA_INTERNAL_KEY=<clave interna Java→Python>

# 4. Levantar todo el stack
docker compose --env-file .env.local up --build -d

# 5. Verificar que todos los servicios están healthy (~90 segundos)
docker compose ps

# 6. Healthcheck del gateway Nginx
curl http://localhost:9090/health
# Respuesta esperada: {"status":"UP","service":"nginx-gateway"}

# 7. Healthcheck de los microservicios (directo, no a través del gateway)
curl http://localhost:8080/actuator/health   # ms-anemiaguard
curl http://localhost:8081/actuator/health   # ms-patient

# 8. Crear usuario admin (manual — no hay seed en Sprint 1)
#    Conectarse a PostgreSQL y ejecutar:
#    INSERT INTO auth.users (email, password_hash, full_name, is_active)
#    VALUES ('admin@anemiaguard.local', '$2a$10$...', 'Administrador', true);
#    -- password_hash generado con bcrypt strength 10

# 9. Login de prueba
curl -X POST http://localhost:9090/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@anemiaguard.local","password":"admin123"}'
# Respuesta: {"accessToken":"...", "refreshToken":"...", "tokenType":"Bearer", ...}
```

### URLs de herramientas de desarrollo

| Herramienta | URL | Credenciales por defecto |
|---|---|---|
| Grafana | http://localhost:3000 | admin / (valor de GRAFANA_PASS en .env.local) |
| Prometheus | http://localhost:9091 | — |
| Loki | http://localhost:3100 | — |
| PgAdmin | http://localhost:5050 | Solo disponible con `--profile dev` |

Para levantar con PgAdmin:
```bash
docker compose --env-file .env.local --profile dev up --build -d
```

### Detener el stack

```bash
docker compose down        # detiene sin borrar datos
docker compose down -v     # detiene y elimina volúmenes (resetea base de datos)
```

---

## 10. Estado del test suite

### ms-anemiaguard

| Tipo | Clases de test | Descripción |
|---|---|---|
| Unit | `LoginUseCaseTest` | Cubre login exitoso, credenciales inválidas, cuenta deshabilitada, refresh válido, replay prevention, logout. |
| Unit | `JwtTokenProviderTest` | Generación y verificación de access/refresh tokens, expiración, claims. |
| Unit | `ValidBirthDateTest` | Validación de la constraint `@ValidBirthDate`. |
| ArchUnit | `PackageRulesTest` | Valida que infrastructure no llame directamente a domain sin pasar por application; que los controllers no accedan a repositories. |
| Integration | `AuthControllerIT` | Test de integración completo con TestContainers (PostgreSQL real). Requiere Docker en el host. |

**Total estimado ms-anemiaguard: ~18 tests**

### ms-patient

| Tipo | Clases de test | Descripción |
|---|---|---|
| Unit | `EmpadronarNinoUseCaseTest` | Empadronamiento con guardianes, sin guardianes, publicación de evento. |
| Unit | `BuscarNinosUseCaseTest` | Búsqueda con filtros, RBAC row-level para PROMOTOR vs otros roles. |
| Unit | `ConsultarHistorialUseCaseTest` | Historial de visitas por niño. |
| Unit | `RegistrarVisitaUseCaseTest` | Registro de visita en estado PENDIENTE. |
| Unit | `CompletarVisitaUseCaseTest` | Completar visita, transición de estado, generación de OutboxEvent. Caso de error: estado inválido. |
| Unit | `SincronizarBatchUseCaseTest` | Batch sync: éxito parcial, duplicados, errores genéricos. |
| Unit | `SubirImagenUseCaseTest` | Upload de imagen con IA disponible y con IA en fallback. |
| Unit | `ReporteZonaQueryImplTest` | Query de reporte con JdbcTemplate mockeado. |
| Unit | `OutboxPublisherTest` | Publicación de eventos pendientes, manejo de errores por evento. |
| Unit | `ReferralFactoryTest` | Creación de derivación desde RiskClassification, rechazo cuando risk no es ALTO. |
| Unit | `CrearDerivacionUseCaseTest` | Listener de RiskClassifiedEvent, creación de Referral, casos de RC/Visit no encontrados. |
| Unit | `PallorLevelTest` | Enumerado PallorLevel. |
| Unit | `ChildSpecsTest` | Specifications JPA para búsqueda de niños. |
| Unit | `ValidBirthDateTest` | Validación de rango de fechas para niños. |
| WireMock | `IaServiceAdapterWireMockTest` | Prueba de IaServiceAdapter contra mock HTTP: respuesta válida, respuesta inválida, timeout → fallback. |
| Unit | `IaServiceAdapterTest` | Test unitario del adapter con Mockito. |
| ArchUnit | `PackageRulesTest` | Reglas de arquitectura hexagonal: capas, dependencias prohibidas. |

**Total ms-patient: 53 tests (unit + ArchUnit + WireMock)**

### Cobertura y pendientes

- La cobertura de las clases de aplicación y dominio es alta (near 100%) para ms-patient.
- **Pendiente:** `IaResultConsumerTest` con TestContainers Redis. `IaResultConsumer` e `IaRecordProcessor` requieren un Redis real para testear el ciclo XREADGROUP/XACK. Esto está fuera del Sprint 1 pero es el gap principal en cobertura de integración.
- Los tests de ms-anemiaguard corren en H2 en modo compatibilidad PostgreSQL para tests unitarios; `AuthControllerIT` usa TestContainers con PostgreSQL real.

---

## 11. Variables de entorno y secretos

| Variable | Servicio | Descripción | Valor mínimo |
|---|---|---|---|
| `JWT_SECRET` | ms-anemiaguard, ms-patient | Clave HMAC para firmar/verificar JWT | 32 caracteres (256 bits) |
| `DB_USER` / `DB_PASS` | Ambos (Flyway) | Usuario admin de PostgreSQL para migraciones | — |
| `JAVA_DB_USER` / `JAVA_DB_PASS` | Ambos (runtime) | Usuario `java_app` creado por V001 | — |
| `PYTHON_DB_PASS` | ms-anemiaguard (V001) | Password del usuario `python_ia` creado por V001 | — |
| `REDIS_PASS` | ms-patient | Password de Redis | — |
| `IA_INTERNAL_KEY` | ms-patient | Clave de autenticación interna Java → Python IA | — |
| `GRAFANA_PASS` | Grafana | Password del admin de Grafana | — |

**Nunca commitear `.env.local`.** El archivo `.env.example` con valores de placeholder está versionado como referencia.

---

*Documento generado al cierre de Sprint 1 — 2026-05-30*
