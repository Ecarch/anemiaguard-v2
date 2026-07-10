# AnemiaguardV2 — Especificación del Sistema

> **Proyecto:** Tamizaje de anemia infantil por palidez conjuntival
> **Organización:** DESCO · UPC 2026
> **Fecha documento:** 2026-06-01
> **Estado general:** Backend Java ✅ · IA Python ✅ · Web ✅ · Mobile 🔄 Sprint 1

---

## Índice

1. [Visión del sistema](#1-visión-del-sistema)
2. [Actores y roles](#2-actores-y-roles)
3. [Historias de usuario](#3-historias-de-usuario)
4. [Criterios de aceptación por módulo](#4-criterios-de-aceptación-por-módulo)
5. [Tareas técnicas — Estado](#5-tareas-técnicas--estado)
6. [Arquitectura de componentes](#6-arquitectura-de-componentes)
7. [Cobertura de endpoints REST](#7-cobertura-de-endpoints-rest)
8. [Pendiente Sprint 2 Mobile](#8-pendiente-sprint-2-mobile)

---

## 1. Visión del sistema

AnemiaguardV2 es un sistema digital de tamizaje de anemia infantil que permite a promotores de salud capturar imágenes de la conjuntiva ocular de niños menores de 3 años en campo, clasificar el riesgo de anemia mediante inteligencia artificial y gestionar derivaciones médicas.

**Problema que resuelve:** El diagnóstico de anemia en zonas rurales requiere análisis de laboratorio que no siempre está disponible. La palidez de la conjuntiva es un indicador clínico confiable que puede evaluarse visualmente y con modelos de visión computacional.

**Flujo principal:**
```
Promotor captura imagen conjuntiva → Sistema analiza con Qwen2.5-VL-7B + RAG NTS-CRED
→ Clasifica riesgo (Bajo/Moderado/Alto) → Si ALTO: crea derivación → Médico atiende
```

---

## 2. Actores y roles

| Rol | Descripción | Canal de acceso |
|---|---|---|
| **PROMOTOR** | Agente de salud de campo. Empadrona niños, registra visitas, captura imágenes, sincroniza offline | App móvil (Android/iOS) |
| **MEDICO** | Médico de establecimiento. Revisa derivaciones urgentes, marca como atendidas | App móvil |
| **SUPERVISOR** | Supervisa actividad de promotores, consulta reportes por zona | Web |
| **ADMIN** | Gestiona usuarios, asigna roles, acceso total | Web |
| **READONLY** | Consulta datos sin modificar | Web |

---

## 3. Historias de usuario

### 3.1 Autenticación y acceso

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-01 | Como **promotor**, quiero ingresar con mi correo y contraseña institucional para acceder al sistema de forma segura | Todos | ✅ Implementado |
| US-02 | Como **promotor**, quiero recibir un código OTP en mi correo para verificar mi cuenta al registrarme | Todos | ✅ Implementado |
| US-03 | Como **usuario**, quiero recuperar mi contraseña mediante un enlace enviado a mi correo | Todos | ✅ Implementado |
| US-04 | Como **admin**, quiero crear cuentas y asignar roles a los usuarios del sistema | ADMIN | ✅ Implementado |
| US-05 | Como **sistema**, quiero bloquear el acceso después de 5 intentos fallidos en 15 minutos para prevenir ataques | Sistema | ✅ Implementado |
| US-06 | Como **usuario**, quiero que mi sesión se renueve automáticamente sin tener que volver a iniciar sesión | Todos | ✅ Implementado |

### 3.2 Empadronamiento de niños

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-07 | Como **promotor**, quiero registrar un nuevo niño con sus datos personales (nombre, fecha de nacimiento, sexo, zona) para iniciar su seguimiento | PROMOTOR, ADMIN | ✅ Implementado |
| US-08 | Como **promotor**, quiero registrar los datos del guardián/tutor del niño durante el empadronamiento | PROMOTOR, ADMIN | ✅ Implementado |
| US-09 | Como **promotor**, quiero registrar los datos del hogar (tipo de vivienda, agua, saneamiento) para el contexto socioeconómico | PROMOTOR, ADMIN | ✅ Implementado |
| US-10 | Como **promotor**, quiero buscar niños ya registrados por nombre, zona o estado de riesgo | Todos | ✅ Implementado |
| US-11 | Como **promotor**, quiero ver el historial completo de visitas de un niño | Todos | ✅ Implementado |

### 3.3 Registro de visitas y captura de imagen

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-12 | Como **promotor**, quiero registrar una visita de campo para un niño incluyendo peso y talla | PROMOTOR | ✅ Implementado |
| US-13 | Como **promotor**, quiero capturar una foto de la conjuntiva ocular del niño con guía visual (óvalo + escaneo) para asegurar una imagen de calidad | PROMOTOR | ✅ Implementado (Mobile: pantalla cámara) |
| US-14 | Como **promotor**, quiero que la app me indique si hay buena luz y si el ojo está bien centrado antes de capturar | PROMOTOR | ✅ UI implementada (stubs de detección IA en mobile) |
| US-15 | Como **promotor**, quiero poder importar una imagen desde la galería si no puedo capturar en el momento | PROMOTOR | ✅ Implementado |
| US-16 | Como **promotor**, quiero que la captura sea automática cuando las condiciones son óptimas (luz + centrado sostenidos 500ms) | PROMOTOR | ✅ Implementado (con stubs) |

### 3.4 Análisis de IA

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-17 | Como **sistema**, quiero analizar automáticamente la imagen de la conjuntiva mediante visión computacional (Qwen2.5-VL-7B) para estimar el nivel de palidez | Sistema | ✅ Implementado |
| US-18 | Como **sistema**, quiero clasificar el riesgo de anemia consultando la normativa NTS-CRED mediante RAG (ChromaDB + multilingual-e5-large) | Sistema | ✅ Implementado |
| US-19 | Como **promotor/médico**, quiero ver el resultado del análisis IA: nivel de palidez, score de confianza, fragmentos normativos usados y clasificación de riesgo | PROMOTOR, MEDICO | ✅ Implementado |
| US-20 | Como **sistema**, quiero procesar los análisis de forma asíncrona (Redis Streams) para no bloquear al promotor | Sistema | ✅ Implementado |
| US-21 | Como **sistema**, quiero manejar errores de IA con Circuit Breaker (fallback graceful) y Dead Letter Queue para reintentos | Sistema | ✅ Implementado |

### 3.5 Derivaciones médicas

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-22 | Como **sistema**, quiero crear automáticamente una derivación cuando el riesgo clasificado es ALTO | Sistema | ✅ Implementado |
| US-23 | Como **médico**, quiero ver la lista de derivaciones pendientes ordenadas por urgencia (días sin atender) | MEDICO, ADMIN | ✅ Implementado |
| US-24 | Como **médico**, quiero ver el detalle de una derivación: datos del niño, resultado IA, justificación normativa | MEDICO | ✅ Implementado |
| US-25 | Como **médico**, quiero marcar una derivación como atendida indicando el centro de salud donde fue atendida | MEDICO, ADMIN | ✅ Implementado |

### 3.6 Sincronización offline

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-26 | Como **promotor**, quiero registrar visitas e imágenes sin conexión a internet para usarlas en zonas rurales sin cobertura | PROMOTOR | ✅ API batch sync implementado |
| US-27 | Como **promotor**, quiero que el sistema sincronice automáticamente los registros pendientes cuando recupere conexión | PROMOTOR | ✅ Backend / 🔄 Mobile Sprint 2 |
| US-28 | Como **promotor**, quiero ver cuántos registros están pendientes de sincronizar y poder forzar la sincronización manualmente | PROMOTOR | ✅ Backend / 🔄 Mobile Sprint 2 |
| US-29 | Como **sistema**, quiero garantizar idempotencia en el sync mediante `syncUuid` para evitar duplicados | Sistema | ✅ Implementado |

### 3.7 Reportes y supervisión

| ID | Historia | Rol | Estado |
|---|---|---|---|
| US-30 | Como **supervisor/admin**, quiero ver un reporte agregado por zona: total niños, promedio Hb, distribución de riesgo | SUPERVISOR, ADMIN | ✅ Implementado |
| US-31 | Como **supervisor**, quiero ver KPIs en el dashboard web: casos totales, tendencia de riesgo, visitas por mes | SUPERVISOR, ADMIN | ✅ Implementado (Web) |

---

## 4. Criterios de aceptación por módulo

### 4.1 Autenticación (ms-auth)

| # | Criterio | Verificación | Estado |
|---|---|---|---|
| AC-01 | El login retorna `accessToken` (JWT 15min) y `refreshToken` (7 días) al proveer credenciales válidas | `POST /api/v1/auth/login` → 200 con ambos tokens | ✅ |
| AC-02 | El login retorna 401 con código `INVALID_CREDENTIALS` al proveer contraseña incorrecta | Response body tiene `type: INVALID_CREDENTIALS` | ✅ |
| AC-03 | Tras 5 intentos fallidos en 15 minutos, los intentos adicionales retornan 429 | Bucket4j rate limiter activo | ✅ |
| AC-04 | El refresh token rota en cada uso (genera nuevo par de tokens) | `POST /api/v1/auth/refresh` → nuevos tokens | ✅ |
| AC-05 | El logout invalida el JTI del token para prevenir replay attacks | Token en blacklist, siguiente uso retorna 401 | ✅ |
| AC-06 | Usuarios con rol `PENDING_APPROVAL` no pueden acceder a endpoints protegidos | 403 hasta que admin apruebe | ✅ |
| AC-07 | Cada acción sensible queda registrada en el audit log de forma inmutable (append-only trigger) | `SELECT * FROM audit_logs` muestra eventos | ✅ |
| AC-08 | Los errores siguen el estándar RFC 9457 (ProblemDetail) con `requestId` MDC trazable | Todas las respuestas de error tienen `requestId` | ✅ |

### 4.2 Gestión de niños y visitas (ms-patient)

| # | Criterio | Verificación | Estado |
|---|---|---|---|
| AC-09 | Empadronar un niño requiere consentimiento del tutor y fecha de nacimiento en rango 180–1080 días | Validación `@ValidBirthDate` + campo consentimiento | ✅ |
| AC-10 | La búsqueda de niños filtra por zona y riesgo respetando RBAC row-level (promotor solo ve sus niños) | `GET /api/v1/ninos?zona=Lima&risk=ALTO` | ✅ |
| AC-11 | Completar una visita encola automáticamente el análisis IA mediante el Outbox Pattern | `clinical.outbox_events` → Redis Stream `ia.jobs` | ✅ |
| AC-12 | El sync batch acepta hasta N visitas, procesa cada una en transacción independiente (REQUIRES_NEW) | Fallo en item 3 no revierte items 1 y 2 | ✅ |
| AC-13 | Los items sync con `syncUuid` repetido se ignoran silenciosamente (idempotencia) | Segunda llamada con mismo UUID → 200 sin duplicado | ✅ |
| AC-14 | La imagen de conjuntiva se valida (brillo, nitidez, detección de ojo) antes de guardarla | `POST /visitas/{id}/imagen` → 422 si calidad insuficiente | ✅ |
| AC-15 | El Circuit Breaker en IaServiceAdapter hace fallback graceful si Python no responde | Visita queda en `PENDIENTE_IA` sin error visible | ✅ |
| AC-16 | Las derivaciones de riesgo ALTO se crean automáticamente por `@EventListener` tras clasificación | `GET /derivaciones?status=PENDIENTE` muestra la nueva | ✅ |

### 4.3 Servicio IA Python (ia-api)

| # | Criterio | Verificación | Estado |
|---|---|---|---|
| AC-17 | El endpoint `/ia/imagen/validar` rechaza imágenes oscuras (brillo < umbral) con `quality_score < 0.4` | POST imagen oscura → 200 `{"quality_valid": false}` | ✅ |
| AC-18 | Qwen2.5-VL-7B clasifica la palidez en 4 niveles: NORMAL, LEVE, MODERADA, SEVERA | Respuesta contiene `pallor_level` y `pallor_score 0-1` | ✅ |
| AC-19 | El RAG recupera fragmentos relevantes del NTS-CRED mediante ChromaDB + multilingual-e5-large | `normative_fragments` contiene texto normativo | ✅ |
| AC-20 | El clasificador de riesgo mapea palidez + contexto normativo → BAJO / MODERADO / ALTO | `risk_level` en respuesta de Redis Stream | ✅ |
| AC-21 | Los jobs fallidos tras 3 reintentos se mueven al DLQ `ia.dlq` con razón del fallo | DLQ handler activo, logs registran el error | ✅ |
| AC-22 | El consumidor Redis Streams usa XREADGROUP con consumer groups para no procesar el mismo job dos veces | `XACK` en cada procesamiento exitoso | ✅ |
| AC-23 | La clave interna `X-Internal-Key` es obligatoria en todos los endpoints internos del servicio IA | Sin header → 403 | ✅ |

### 4.4 Web admin (anemiaguard-web)

| # | Criterio | Verificación | Estado |
|---|---|---|---|
| AC-24 | El login web guarda el JWT en cookie httpOnly para prevenir XSS | DevTools → Cookies → `anemiaguard_token` httpOnly | ✅ |
| AC-25 | El middleware de Next.js redirige a `/login` si el token es inválido o expirado | Navegar a `/dashboard` sin token → redirect | ✅ |
| AC-26 | El dashboard muestra KPIs (total niños, riesgo alto, visitas semana, pendientes) con gráfico de barras y dona | Componentes `VisitasBarChart`, `RiskDonutChart` | ✅ |
| AC-27 | La pantalla de niños lista con badge de riesgo de color y permite búsqueda por nombre | Página `/ninos` con filtros | ✅ |
| AC-28 | El resultado IA muestra imagen, palidez, score, fragmentos normativos y riesgo con color semafórico | Página `/visitas/{id}/resultado` | ✅ |
| AC-29 | Cada rol ve solo los items del menú correspondientes a sus permisos | Middleware verifica `role` del JWT | ✅ |

### 4.5 App móvil (anemiaguard_mobile) — Sprint 1

| # | Criterio | Verificación | Estado |
|---|---|---|---|
| AC-30 | La pantalla de cámara muestra el feed en tiempo real con óvalo cian + glow + brackets | Ejecutar app en dispositivo físico | ✅ |
| AC-31 | Los chips "Buena luz" / "Centrando" reaccionan en tiempo real al estado de calidad | Cambios de estado visibles en UI | ✅ (stubs) |
| AC-32 | Al capturar: destello blanco + háptico + navegación a revisión de foto | Tap en botón de captura | ✅ |
| AC-33 | Si el permiso de cámara es denegado, se muestra pantalla de error con botón a ajustes del sistema | Denegar permiso en settings del SO | ✅ |
| AC-34 | El proyecto Flutter compila sin errores con todas las dependencias declaradas | `flutter analyze` → No issues found | ✅ |
| AC-35 | Login: campos email/contraseña con validación, botón loading, error con SnackBar | — | 🔄 En implementación |
| AC-36 | Registro: stepper 3 pasos (datos / credenciales / rol+consentimiento) | — | 🔄 En implementación |
| AC-37 | OTP: 6 cuadros con auto-foco y navegación entre dígitos | — | 🔄 En implementación |
| AC-38 | GoRouter redirige automáticamente según token y rol tras login | — | 🔄 En implementación |

---

## 5. Tareas técnicas — Estado

### 5.1 Backend Java — ✅ COMPLETO

| Tarea Técnica | Componente | Patrón | Tests |
|---|---|---|---|
| Hexagonal architecture setup (3 capas) | ms-patient | — | ArchUnit |
| JWT auth + refresh + blacklist JTI | ms-auth | — | 18 tests |
| Rate limiting Bucket4j | ms-auth | — | Integration |
| RBAC con `@PreAuthorize` | ms-auth | — | ✅ |
| Audit log PostgreSQL trigger | ms-auth | Append-only | ✅ |
| `@ValidBirthDate` custom constraint | ms-patient | Bean Validation | Unit |
| `EmpadronarNinoUseCase` + Factory | ms-patient | Factory Method | Unit |
| `ChildSpecs` filtros dinámicos | ms-patient | Specification | Unit |
| `CompletarVisitaUseCase` + Outbox | ms-patient | Outbox Pattern | Unit |
| `SincronizarBatchUseCase` + REQUIRES_NEW | ms-patient | Saga | Unit |
| `SubirImagenUseCase` + ImageStorage port | ms-patient | Port/Adapter | Unit |
| Feign ACL (IaServiceClient + IaServiceAdapter) | ms-patient | Anti-Corruption | Unit |
| Circuit Breaker Resilience4j | ms-patient | Circuit Breaker | — |
| OutboxPublisher @Scheduled | ms-patient | Outbox | Integration |
| IaResultConsumer + IaRecordProcessor | ms-patient | Event Sourcing | Integration |
| Domain Events (@EventListener) | ms-patient | Choreography | Unit |
| ReporteZonaQueryImpl CQRS-lite | ms-patient | CQRS | Integration |
| GlobalExceptionHandler ProblemDetail RFC 9457 | Ambos | — | ✅ |
| ArchUnit rules (3 reglas) | ms-patient | — | ArchUnit |
| ValidBirthDate + ValidPallorLevel | ms-patient | — | Unit |
| LocalFileStorageAdapter | ms-patient | Adapter | Unit |

**Total tests Java:** ~83 (ms-auth: 18 · ms-patient: 65)

---

### 5.2 Servicio IA Python — ✅ COMPLETO

| Tarea Técnica | Módulo | Estado |
|---|---|---|
| FastAPI app + lifespan + config (Pydantic BaseSettings) | main.py | ✅ |
| `X-Internal-Key` auth dependency | api/dependencies.py | ✅ |
| `POST /ia/imagen/validar` + `GET /ia/health` | api/routers | ✅ |
| Validación imagen: brillo (PIL), nitidez (cv2.Laplacian), detección ojo (Haar) | image_quality/ | ✅ |
| ModelLoader singleton lazy (Qwen2.5-VL-7B + processor) | vision/model_loader.py | ✅ |
| ConjunctivaAnalyzer: prompt engineering + inferencia + parse | vision/conjunctiva_analyzer.py | ✅ |
| PallorClassifier: mapeo VL → PallorLevel | vision/pallor_classifier.py | ✅ |
| ChromaDB PersistentClient + indexer NTS-CRED | vectorstore/ | ✅ |
| RAG pipeline LCEL: retriever → prompt → Qwen → parser | rag/pipeline.py | ✅ |
| RiskClassifier: palidez + RAG → BAJO/MODERADO/ALTO | rag/risk_classifier.py | ✅ |
| ETL schemas Pydantic v2 + normalizer rangos clínicos | etl/ | ✅ |
| JobConsumer XREADGROUP `ia.jobs` | workers/job_consumer.py | ✅ |
| ResultPublisher XADD `ia.results` | workers/result_publisher.py | ✅ |
| DLQ handler (3 reintentos → ia.dlq) | workers/dlq_handler.py | ✅ |
| asyncpg pool + vision_assessment_repo + risk_classification_repo | db/ | ✅ |
| X-Request-Id middleware (MDC equivalente) | middleware/ | ✅ |
| Script indexación NTS-CRED one-time | scripts/index_nts_cred.py | ✅ |

**Bugs corregidos en desarrollo:** PIL images via process_vision_info · inputs.to(model.device) · generated tokens trim · LCEL RunnablePassthrough.assign · json.dumps(normative_fragments) · b"visitId" camelCase Redis field

---

### 5.3 Web Frontend Next.js 15 — ✅ COMPLETO

| Tarea Técnica | Archivo | Estado |
|---|---|---|
| App Router + middleware JWT (cookie httpOnly) | middleware.ts | ✅ |
| Login screen + auth action | app/(auth)/login/page.tsx | ✅ |
| Dashboard KPIs + BarChart + DonutChart (Recharts) | app/(dashboard)/page.tsx | ✅ |
| Niños list + filtros + badge riesgo | app/(dashboard)/ninos/page.tsx | ✅ |
| Detalle niño + timeline visitas | app/(dashboard)/ninos/[id]/page.tsx | ✅ |
| Resultado IA (imagen + evaluación + riesgo) | app/(dashboard)/visitas/[id]/resultado/page.tsx | ✅ |
| Derivaciones list | app/(dashboard)/derivaciones/page.tsx | ✅ |
| Usuarios CRUD | app/(dashboard)/usuarios/page.tsx | ✅ |
| Reportes zona | app/(dashboard)/reportes/page.tsx | ✅ |
| Perfil usuario | app/(dashboard)/perfil/page.tsx | ✅ |
| Sidebar + Header + NavItem | components/layout/ | ✅ |
| KpiCard + VisitasBarChart + RiskDonutChart | components/dashboard/ | ✅ |
| Dio-equivalente: lib/api.ts + lib/tokens.ts + lib/auth.ts | lib/ | ✅ |
| TypeScript types compartidos | lib/types.ts | ✅ |

**Build:** `next build` → ✅ BUILD SUCCESS (sin errores ESLint ni TypeScript)

---

### 5.4 App Móvil Flutter — 🔄 Sprint 1 en progreso

| Tarea Técnica | Archivo | Estado |
|---|---|---|
| Pantalla de cámara completa (6 estados, visor, glass buttons) | lib/features/camera/ | ✅ |
| AppColors (paleta completa) | lib/core/theme/app_colors.dart | ✅ |
| CameraTheme (tokens oscuros) | lib/core/theme/camera_theme.dart | ✅ |
| CameraState + CameraNotifier + QualityAnalyzer stubs | lib/features/camera/ | ✅ |
| GlassButton + StatusChip + CaptureButton + CameraViewfinder | lib/features/camera/widgets/ | ✅ |
| **flutter create** scaffold + permisos Android/iOS | android/ ios/ | ✅ |
| pubspec.yaml con todas las dependencias | pubspec.yaml | ✅ |
| AppTheme Material3 light | lib/core/theme/app_theme.dart | ✅ |
| AuthStorage (flutter_secure_storage) | lib/core/storage/auth_storage.dart | 🔄 |
| AuthState + AuthNotifier | lib/core/auth/ | 🔄 |
| Dio ApiClient + JWT interceptor (401 auto-refresh) | lib/core/network/ | 🔄 |
| Drift DB schema (local_visits + syncUuid) | lib/core/storage/app_database.dart | 🔄 |
| VisitDao (findUnsyncedVisits, markSynced) | lib/core/storage/visit_dao.dart | 🔄 |
| GoRouter con redirect guard por token + rol | lib/core/router/app_router.dart | 🔄 |
| LoginScreen + LoginNotifier + tests | lib/features/auth/login/ | 🔄 |
| RegisterScreen 3 pasos + RegisterNotifier | lib/features/auth/register/ | 🔄 |
| VerifyEmailScreen OTP 6 dígitos | lib/features/auth/verify_email/ | 🔄 |
| ForgotPasswordScreen + success state | lib/features/auth/forgot_password/ | 🔄 |
| HomeScreen PROMOTOR (KPIs + lista + FAB) | lib/features/home/ | ⏳ Sprint 2 |
| ChildrenScreen (lista + búsqueda) | lib/features/children/ | ⏳ Sprint 2 |
| NewVisitScreen (formulario + cámara integrada) | lib/features/visits/ | ⏳ Sprint 2 |
| SyncScreen (cola offline + estado) | lib/features/sync/ | ⏳ Sprint 2 |
| MedicoHomeScreen (derivaciones urgentes) | lib/features/home/ | ⏳ Sprint 3 |
| ReferralsScreen (tabs pendientes/atendidas) | lib/features/referrals/ | ⏳ Sprint 3 |
| ProfileScreen | lib/features/profile/ | ⏳ Sprint 3 |
| SyncService (ConnectivityPlus + push automático) | lib/core/connectivity/ | ⏳ Sprint 4 |

---

## 6. Arquitectura de componentes

```
┌─────────────────────────────────────────────────────────────────┐
│                        CLIENTES                                  │
│  anemiaguard-web (Next.js 15)  │  anemiaguard_mobile (Flutter)  │
└───────────────────┬────────────────────────────┬────────────────┘
                    │                            │
                    ▼                            ▼
┌─────────────────────────────────────────────────────────────────┐
│                    NGINX :9090  (API Gateway)                    │
└──────────────────┬──────────────────────────────────────────────┘
                   │
        ┌──────────┴──────────┐
        ▼                     ▼
┌───────────────┐    ┌────────────────┐
│  ms-auth :8082 │    │ ms-patient :8080│
│  Spring Boot  │    │  Spring Boot   │
│  PostgreSQL   │    │  PostgreSQL    │
│  JWT + RBAC   │    │  Hexagonal     │
└───────────────┘    └───────┬────────┘
                             │ Redis Streams
                             │ ia.jobs / ia.results
                             ▼
                   ┌──────────────────┐
                   │  ia-api :8000     │
                   │  FastAPI + Python │
                   │  Qwen2.5-VL-7B   │
                   │  ChromaDB RAG    │
                   └──────────────────┘

Infra: PostgreSQL · Redis · Grafana · Prometheus · Loki · Nginx
```

**Bases de datos:**

| Schema | Dueño | Tablas principales |
|---|---|---|
| `auth` | ms-auth | users, roles, user_roles, permissions, refresh_tokens, jti_blacklist, audit_logs |
| `clinical` | ms-patient | children, guardians, household_data, visits, conjunctiva_images, outbox_events |
| `ia` | ia-api (escritura) / ms-patient (lectura) | vision_assessments, risk_classifications |
| `referrals` | ms-patient | referrals |

---

## 7. Cobertura de endpoints REST

### ms-auth

| Método | Endpoint | Rol requerido |
|---|---|---|
| POST | `/api/v1/auth/login` | Público |
| POST | `/api/v1/auth/refresh` | Público |
| POST | `/api/v1/auth/logout` | Autenticado |
| GET | `/api/v1/admin/users` | ADMIN |
| GET | `/api/v1/admin/users/{id}` | ADMIN |
| POST | `/api/v1/admin/users` | ADMIN |
| PUT | `/api/v1/admin/users/{id}` | ADMIN |
| DELETE | `/api/v1/admin/users/{id}` | ADMIN |
| POST | `/api/v1/admin/users/{id}/roles` | ADMIN |

### ms-patient

| Método | Endpoint | Rol requerido |
|---|---|---|
| POST | `/api/v1/ninos` | PROMOTOR, ADMIN |
| GET | `/api/v1/ninos` | Todos |
| GET | `/api/v1/ninos/{id}/historial` | Todos |
| POST | `/api/v1/visitas` | PROMOTOR |
| PUT | `/api/v1/visitas/{id}/completar` | PROMOTOR |
| GET | `/api/v1/visitas/{id}/resultado` | Todos |
| POST | `/api/v1/visitas/sync` | PROMOTOR |
| POST | `/api/v1/visitas/{id}/imagen` | PROMOTOR |
| GET | `/api/v1/derivaciones` | MEDICO, ADMIN, SUPERVISOR |
| GET | `/api/v1/derivaciones/nino/{id}` | Todos |
| PUT | `/api/v1/derivaciones/{id}/atender` | MEDICO, ADMIN |
| GET | `/api/v1/reportes/zona` | ADMIN, SUPERVISOR |

### ia-api (interno, no expuesto por Nginx)

| Método | Endpoint | Auth |
|---|---|---|
| POST | `/ia/imagen/validar` | X-Internal-Key |
| GET | `/ia/health` | Público |

---

## 8. Pendiente Sprint 2 Mobile

Tras completar el Sprint 1 (Foundation + Auth), el Sprint 2 implementará:

**PROMOTOR features:**
- `HomeScreen` — KPIs + lista de niños pendientes + FAB "Nueva visita"
- `ChildrenScreen` — Lista con badge de riesgo + búsqueda
- `NewVisitScreen` — Formulario + integración con `CameraScreen` existente
- `SyncScreen` — Cola offline, contador, botón sincronizar

**Criterios de aceptación Sprint 2:**
- Promotor puede registrar visita completa (datos + imagen) desde el móvil
- La visita se guarda offline si no hay conexión (Drift local)
- Al recuperar conexión: `SyncService.push()` envía batch automáticamente
- `syncUuid` (UUIDv4) garantiza idempotencia en el backend

**Sprint 3 Mobile — MEDICO:**
- `MedicoHomeScreen` — KPIs + derivaciones urgentes
- `ReferralsScreen` — Tabs Pendientes/Atendidas con `AtenderDerivacionSheet`
- `ProfileScreen` — Info usuario + logout + cambiar contraseña

---

*AnemiaguardV2 · Especificación del Sistema · 2026-06-01 · DESCO — UPC 2026*
