# Sprint 1 — Gaps (qué falta)

> Estado al 2026-05-29. Comparado contra `specs/2026-05-27-sprint1-design.md`.

---

## FASE 1 — Refactor de arquitectura

### ms-anemiguard

| # | Qué falta | Detalle |
|---|---|---|
| 1 | Mover repositorios | `domain/repository/` → `infrastructure/persistence/` (4 archivos: User, Role, TokenBlacklist, AuditLog) |
| 2 | Mover servicios | `domain/service/AuthService` → `application/auth/LoginUseCase`, `UserService` → `application/user/UserCrudUseCase` |
| 3 | Reorganizar controllers | `api/controller/` → `api/auth/AuthController` + `api/admin/AdminUserController` (solo cambio de package) |
| 4 | DomainException base | Crear `domain/exception/DomainException`, `InvalidCredentialsException`, `AccountDisabledException` |
| 5 | GlobalExceptionHandler | Reescribir con `ProblemDetail` RFC 9457 (actualmente lanza ResponseEntity plano) |
| 6 | ValidBirthDate | `shared/validation/ValidBirthDate` + `ValidBirthDateValidator` (ventana 180–1080 días) |
| 7 | ArchUnit | `PackageRulesTest` — 3 reglas: domain puro, controllers no llaman repos, capas respetadas |
| 8 | Dep pom.xml | `archunit-junit5:1.3.0` (scope test) |

### ms-patient

| # | Qué falta | Detalle |
|---|---|---|
| 9 | Mover repositorios | `domain/repository/` → `infrastructure/persistence/child/` y `infrastructure/persistence/visit/` |
| 10 | Reorganizar domain models | `domain/model/` → `domain/child/` (Child, Guardian) + `domain/visit/` (Visit, NutritionalData) |
| 11 | Enums faltantes | `domain/child/Sex.java`, `domain/visit/VisitStatus.java` |
| 12 | MdcRequestIdFilter | Nuevo filtro en `security/` — separa MDC de JwtAuthenticationFilter (SRP) |
| 13 | GlobalExceptionHandler | Igual que #5 — ProblemDetail |
| 14 | DomainException | `domain/shared/DomainException.java` |
| 15 | ChildSpecs estático | `domain/child/spec/ChildSpecs.java` — reemplaza `ChildSpecification` (Spring component) con métodos estáticos |
| 16 | ArchUnit | `PackageRulesTest` — mismas 3 reglas |
| 17 | ValidBirthDate | Mismo que #6 en `shared/validation/` |
| 18 | Deps pom.xml | `archunit-junit5:1.3.0`, `wiremock-standalone:3.6.0`, `spring-boot-starter-data-redis` |

---

## FASE 2 — CRUD Clínico (ms-patient)

| # | Qué falta | Detalle |
|---|---|---|
| 19 | Child factory method | `Child.empadronar(req, promotorId)` — constructor privado + static factory |
| 20 | HouseholdData entity | `domain/child/HouseholdData.java` + `infrastructure/persistence/child/HouseholdDataRepository` |
| 21 | DomainEvent sealed | `domain/shared/DomainEvent.java` + `ChildEnrolledEvent`, `VisitCompletedEvent`, `RiskClassifiedEvent` |
| 22 | Value Objects | `domain/ia/PallorLevel.java` (record con validación), `domain/ia/RiskLevel.java` (enum con `requiereDerivacion()`) |
| 23 | EmpadronarNinoUseCase | `application/child/EmpadronarNinoUseCase` — reemplaza `ChildService.create()` |
| 24 | BuscarNinosUseCase | `application/child/BuscarNinosUseCase` — RBAC row-level: PROMOTOR filtra por `promotorId`, SUPERVISOR/ADMIN ven todo |
| 25 | ConsultarHistorialUseCase | `application/child/ConsultarHistorialUseCase` — visitas de un niño |
| 26 | RegistrarVisitaUseCase | `application/visit/RegistrarVisitaUseCase` — crea visita `PENDIENTE` |
| 27 | CompletarVisitaUseCase | `application/visit/CompletarVisitaUseCase` — peso/talla, status → `PENDIENTE_IA`, persiste OutboxEvent |
| 28 | SincronizarBatchUseCase | `application/visit/SincronizarBatchUseCase` + `SyncItemService` (bean separado con `REQUIRES_NEW`) |
| 29 | DTOs actualizados | Renombrar `CreateChildRequest` → `EmpadronamientoRequest`, `CreateVisitRequest` → `RegistrarVisitaRequest`, + `SyncVisitaItem`, `ChildDTO`, `VisitDTO` |
| 30 | Controllers actualizados | `api/child/ChildController`, `api/visit/VisitController`, `api/visit/BatchSyncController` |
| 31 | ReporteZonaQuery | `shared/query/ReporteZonaQuery` (interfaz) + `ReporteZonaQueryImpl` (JdbcTemplate, cross-schema SQL) + `ReporteZonaController` |

---

## FASE 3 — Integración IA (ms-patient)

| # | Qué falta | Detalle |
|---|---|---|
| 32 | V004 migración | `clinical.outbox_events` table + índice parcial `WHERE published_at IS NULL` |
| 33 | OutboxEvent entity | `infrastructure/persistence/outbox/OutboxEvent.java` + `OutboxRepository` |
| 34 | Referral entities | `domain/referral/Referral.java`, `ReferralStatus.java`, `ReferralFactory.java` + `infrastructure/persistence/referral/ReferralRepository` |
| 35 | IA domain entities | `domain/ia/VisionAssessment.java`, `domain/ia/RiskClassification.java` + repos en `infrastructure/persistence/ia/` |
| 36 | IaService port | `application/port/IaService.java` (interfaz) + DTOs externos (`IaImagenRequestExterno`, `IaImagenResponseExterno`) |
| 37 | IaServiceClient | `infrastructure/feign/IaServiceClient.java` — espejo del JSON Python |
| 38 | IaServiceAdapter | `infrastructure/feign/IaServiceAdapter.java` — ACL, implementa `IaService`, `@CircuitBreaker` con fallback |
| 39 | FeignInterceptor | `infrastructure/feign/FeignInterceptor.java` — añade `X-Internal-Key` y `X-Request-Id` (MDC) |
| 40 | SubirImagen + EncolarAnalisis | `application/image/SubirImagenUseCase`, `EncolarAnalisisIaUseCase` + `api/image/ImageController` |
| 41 | RedisConfig | `infrastructure/config/RedisConfig.java` — `StringRedisTemplate` + `@EnableScheduling` |
| 42 | RedisStreamPublisher | `infrastructure/messaging/RedisStreamPublisher.java` |
| 43 | OutboxPublisher | `infrastructure/persistence/outbox/OutboxPublisher.java` — `@Scheduled(fixedDelay=1000)` |
| 44 | IaResultConsumer | `infrastructure/messaging/IaResultConsumer.java` — XREADGROUP, sin `@Transactional` |
| 45 | IaRecordProcessor | `infrastructure/messaging/IaRecordProcessor.java` — bean separado, `@Transactional` por record |
| 46 | CrearDerivacionUseCase | `application/referral/CrearDerivacionUseCase.java` — `@EventListener` de `RiskClassifiedEvent` |
| 47 | application.yml Redis | `spring.data.redis.*` + `scheduling.outbox-delay-ms` + `scheduling.ia-result-delay-ms` |
| 48 | docker-compose | Añadir `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASS` al bloque env de `ms-patient` |

---

## Tests faltantes

| Test | Herramienta | Verifica |
|---|---|---|
| `ValidBirthDateTest` | JUnit 5 puro | Boundary 180/1080 días |
| `PallorLevelTest` | JUnit 5 puro | Validación en compact constructor |
| `ChildSpecsTest` | JUnit 5 + Mockito | Cada spec + composición |
| `EmpadronarNinoUseCaseTest` | Mockito | Save + evento publicado |
| `SincronizarBatchUseCaseTest` | Mockito | REQUIRES_NEW aísla fallos |
| `OutboxPublisherTest` | Mockito | publishedAt seteado tras éxito |
| `PackageRulesTest` (ambos servicios) | ArchUnit | 3 reglas de capas |
| `IaServiceAdapterTest` | WireMock | Traducción ACL + fallback circuit breaker |
| `IaResultConsumerTest` | TestContainers Redis | XREADGROUP + ACK + evento publicado |

---

## Resumen

| Fase | Items faltantes |
|---|---|
| Fase 1 — Arquitectura | 18 (reorganización de packages + infraestructura base) |
| Fase 2 — CRUD Clínico | 13 (use cases + controllers + CQRS) |
| Fase 3 — Integración IA | 17 (Outbox + Redis Streams + ACL Feign) |
| Tests | 9 test classes |
| **Total** | **~48 gaps** |

Sprint 0 está 100% completo (schemas, Nginx, Loki, Promtail).
