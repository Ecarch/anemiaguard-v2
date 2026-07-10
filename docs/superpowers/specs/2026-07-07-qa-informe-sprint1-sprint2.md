# QA Senior — Informe de Fallos Potenciales en Pruebas
## AnemiaGuard v2 · Sprint 1 + Sprint 2 · Backend REST

**Fecha:** 2026-07-07  
**Autor:** QA Senior (análisis estático sobre código real en `X:\JAVA 2026\anemiaguard-v2`)  
**Servicios analizados:** `ms-anemiaguard` (auth, :8080) · `ms-patient` (clínico, :8081)  
**Tests existentes base:** 18 en ms-anemiaguard · 65 en ms-patient · 3 reglas ArchUnit por servicio

---

## Leyenda de prioridades

| Sigla | Significado |
|---|---|
| **C** | CRÍTICO — falla de seguridad o pérdida de datos |
| **A** | ALTO — funcionalidad core rota |
| **M** | MEDIO — comportamiento incorrecto pero no bloqueante |
| **B** | BAJO — calidad, consistencia, cobertura cosmética |

Columna **Existe**: ✅ cubierto · ⚠️ parcialmente cubierto · ❌ no existe ningún test

---

## 1. ms-anemiaguard

### 1.1 `POST /api/v1/auth/login`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| L-01 | Login con credenciales válidas → 200 + access token + refresh token | Happy path | ✅ | — | |
| L-02 | Email inexistente → 401 | Error | ✅ | — | |
| L-03 | Password incorrecto → 401 | Error | ✅ | — | |
| L-04 | Usuario inactivo (`is_active=false`) → 401 | Error | ✅ | — | |
| L-05 | Email en blanco → 400 con detalle de campo | Validación | ✅ | — | |
| L-06 | Password en blanco → 400 | Validación | ✅ | — | |
| L-07 | 6° intento desde misma IP → 429 con header `Retry-After` | Rate limit | ❌ | **C** | `RateLimitingFilter` no tiene ningún test. Si Bucket4j está mal configurado, el rate limit puede no dispararse nunca. |
| L-08 | Tras 429, esperar ventana de 15 min → 200 de nuevo | Rate limit | ❌ | **A** | |
| L-09 | Requests concurrentes desde misma IP (race condition en Caffeine) | Rate limit | ❌ | **A** | Caffeine es thread-safe pero la composición Bucket4j+Caffeine puede tener window race. |
| L-10 | Email con trailing whitespace `"user@test.com "` → 401 coherente | Edge case | ❌ | **A** | Si el repo busca con `findByEmail(email)` sin `.strip()`, el usuario no puede hacer login aunque sus credenciales sean correctas. |
| L-11 | Email en mayúsculas `"USER@TEST.COM"` vs guardado en minúsculas | Edge case | ❌ | **A** | La columna `auth.users.email` no tiene `COLLATE CITEXT`. Login puede fallar por case. |
| L-12 | Body `{"email": null, "password": null}` → 400, no 500 NPE | Validación | ❌ | **A** | Sin `@NotNull` explícito en `LoginRequest`, puede llegar null al use case y lanzar NPE. |
| L-13 | Body vacío `{}` → 400 con detalle de ambos campos requeridos | Validación | ❌ | **M** | |
| L-14 | `Content-Type` ausente en request → 415 o 400 coherente | Protocolo | ❌ | **M** | |
| L-15 | Password con caracteres especiales `!"#$%&/()=` → login correcto | Edge case | ❌ | **M** | BCrypt trabaja sobre bytes; debería funcionar, pero no está verificado. |
| L-16 | SQL injection en email `"admin@x.com' OR '1'='1"` → 401, no crash | Seguridad | ❌ | **A** | JPA usa queries parametrizadas; debería ser seguro, pero no probado. |
| L-17 | Response shape completa: `tokenType`, `expiresIn`, `userId`, `roles` presentes | Contrato API | ❌ | **M** | Tests actuales verifican status code pero no la forma de la respuesta. |
| L-18 | Access token contiene claim `"type": "access"` (no `"refresh"`) | Seguridad | ❌ | **C** | Si la distinción de tipos no existe, cualquier token puede usarse en `/refresh`. Ver L-25. |
| L-19 | `jti` en access token es UUID único (no repetido entre sesiones) | Seguridad | ✅ | — | `JwtTokenProviderTest#jtiUniqueness` lo cubre. |
| L-20 | `Retry-After` header tiene valor numérico correcto (segundos restantes) | Rate limit | ❌ | **M** | |

---

### 1.2 `POST /api/v1/auth/refresh`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| R-01 | Refresh token válido → nuevo par access+refresh | Happy path | ✅ | — | |
| R-02 | Replay: usar refresh token ya consumido → 401 | Seguridad | ✅ | — | |
| R-03 | **Access token usado como refresh token** → 401 | Seguridad | ❌ | **C** | `JwtAuthenticationFilter` en ms-anemiaguard verifica JWT pero no el claim `type`. Si `JwtTokenProvider.verify()` no rechaza tokens sin `type=refresh`, el endpoint acepta access tokens como refresh, permitiendo generar tokens indefinidamente con un solo access token robado. |
| R-04 | Refresh token expirado (7 días + 1 seg) → 401, no 500 | Error | ❌ | **A** | Auth0 JWT lanza `TokenExpiredException`; debe ser capturado y mapeado a 401, no dejar subir la excepción. |
| R-05 | JWT malformado (string random) → 401 | Error | ❌ | **A** | |
| R-06 | JWT con firma inválida (secret modificado) → 401 | Seguridad | ❌ | **A** | |
| R-07 | Body vacío / sin campo refresh token → 400 | Validación | ❌ | **M** | |
| R-08 | Refresh token de usuario diferente (cross-user) → 401 | Seguridad | ❌ | **C** | El `sub` del token debe coincidir con el usuario real en DB. |

---

### 1.3 `POST /api/v1/auth/logout`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| LO-01 | Logout → JTI en `token_blacklist` | Happy path | ✅ | — | Unit test cubre, no IT. |
| LO-02 | **IT end-to-end: login → logout → reuso del token → 401** | IT | ❌ | **A** | Flujo completo nunca validado contra base de datos real. |
| LO-03 | Logout con token expirado → comportamiento definido | Edge case | ❌ | **M** | ¿401 porque el filtro rechaza el token expirado antes de llegar al use case? ¿O 204 aceptando la revocación? Comportamiento inconsistente si no está especificado. |
| LO-04 | Doble logout (mismo token) → 2° intento → 401 | Seguridad | ❌ | **A** | El token ya está en blacklist; el filtro debe rechazarlo antes de que llegue al controlador. |
| LO-05 | Sin `Authorization` header → 401 | Error | ❌ | **M** | |
| LO-06 | `Authorization: Token eyJ...` (sin "Bearer") → 401 | Error | ❌ | **B** | |
| LO-07 | `Authorization: Bearer ` (vacío tras prefijo) → 401 o 400 | Error | ❌ | **B** | |

---

### 1.4 `GET /api/v1/admin/users`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| AU-01 | Sin auth → 401 | Seguridad | ✅ | — | |
| AU-02 | Con token ADMIN → 200 con Page | Happy path | ❌ | **A** | Solo se prueba sin auth; nunca con rol válido. |
| AU-03 | Con PROMOTOR → 403 | RBAC | ❌ | **C** | @PreAuthorize en clase no tiene test de rol incorrecto. |
| AU-04 | Con MEDICO → 403 | RBAC | ❌ | **C** | |
| AU-05 | Con SUPERVISOR → 403 | RBAC | ❌ | **C** | |
| AU-06 | Con READONLY → 403 | RBAC | ❌ | **C** | |
| AU-07 | DB vacía → Page vacía (no 404 ni NPE) | Edge case | ❌ | **A** | |
| AU-08 | Paginación: `?page=1&size=5&sort=createdAt,desc` funciona | Funcional | ❌ | **M** | |
| AU-09 | `size=1000` → ¿respeta límite máximo o devuelve 1000 registros? | Performance | ❌ | **M** | Sin cap en Pageable, puede causar timeout con tablas grandes. |

---

### 1.5 `POST /api/v1/admin/users`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| CU-01 | Crear usuario con todos los campos → 201 con UserResponse | Happy path | ❌ | **A** | Sin ningún test de controller. |
| CU-02 | Email duplicado → 409 Conflict | Error | ❌ | **A** | Constraint `UNIQUE(email)` existe en DB. Si no se captura `DataIntegrityViolationException`, devuelve 500. |
| CU-03 | Email con formato inválido → 400 | Validación | ❌ | **M** | |
| CU-04 | `password` vacío o null → 400 (no debe aceptarse) | Validación | ❌ | **A** | Si BCrypt recibe string vacío, genera hash válido. El usuario puede crearse sin contraseña funcional. |
| CU-05 | `fullName` null → 400 | Validación | ❌ | **M** | |
| CU-06 | Usuario creado sin asignar roles → ¿puede hacer algo? | Funcional | ❌ | **M** | |

---

### 1.6 `PUT /api/v1/admin/users/{id}`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| UU-01 | Actualizar usuario existente → 200 | Happy path | ❌ | **A** | |
| UU-02 | UUID no encontrado → 404 | Error | ❌ | **A** | |
| UU-03 | UUID malformado `"not-a-uuid"` → 400 | Validación | ❌ | **M** | Sin `@Valid` en `@PathVariable UUID`, Spring puede lanzar `MethodArgumentTypeMismatchException`. Mapeo a 400 debe verificarse. |
| UU-04 | `is_active=false` → usuario no puede hacer login | Funcional | ❌ | **A** | Cambia estado pero ¿se invalidan sus tokens activos? No se invalidan (no hay mecanismo). Bug documentado. |
| UU-05 | ¿`UpdateUserRequest` permite cambiar email? | Diseño | ❌ | **A** | Cambiar email sin verificación rompe el flujo de identidad. |

---

### 1.7 `DELETE /api/v1/admin/users/{id}`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| DU-01 | Eliminar usuario existente → 204 | Happy path | ❌ | **A** | |
| DU-02 | UUID no encontrado → 404 | Error | ❌ | **A** | |
| DU-03 | Usuario eliminado con tokens activos → tokens siguen válidos en ms-patient | Seguridad | ❌ | **C** | ms-patient no consulta blacklist ni existencia del usuario. Un usuario eliminado puede seguir operando en ms-patient hasta que expire su JWT. |
| DU-04 | Admin elimina su propia cuenta → ¿protección? | Edge case | ❌ | **M** | |

---

### 1.8 `POST /api/v1/admin/users/{id}/roles`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| AR-01 | Asignar roles válidos → 200 con roles actualizados | Happy path | ❌ | **A** | |
| AR-02 | Rol inexistente `"SUPERADMIN"` → 400/404 | Error | ❌ | **A** | Si no se valida contra el catálogo, puede causar `DataIntegrityViolationException` → 500. |
| AR-03 | Lista vacía `[]` → limpia todos los roles del usuario | Edge case | ❌ | **C** | La semántica es "reemplaza todos los roles". Lista vacía = sin acceso. No está documentado ni testeado. Admin podría accidentalmente dejar a otro admin sin acceso. |
| AR-04 | `null` en lugar de lista → 400 | Validación | ❌ | **M** | |
| AR-05 | Usuario no encontrado → 404 | Error | ❌ | **A** | |

---

## 2. ms-patient

### 2.1 `POST /api/v1/ninos`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| N-01 | Empadronamiento con guardián → 201 con ChildDTO | Happy path | ✅ | — | Unit. Sin IT. |
| N-02 | Empadronamiento sin guardián → 201 | Happy path | ✅ | — | |
| N-03 | `birthDate` dentro de rango (180-1080 días) → válido | Validación | ✅ | — | |
| N-04 | `birthDate` fuera de rango → 400 | Validación | ✅ | — | |
| N-05 | `birthDate` exactamente 180 días → válido (límite inferior) | Boundary | ❌ | **A** | Constraint DB es `>= 180`. La condición `>=` vs `>` puede diferir entre `@ValidBirthDate` y el check de DB. |
| N-06 | `birthDate` exactamente 179 días → 400 (justo fuera) | Boundary | ❌ | **A** | |
| N-07 | `birthDate` exactamente 1080 días → válido (límite superior) | Boundary | ❌ | **A** | |
| N-08 | `birthDate` exactamente 1081 días → 400 | Boundary | ❌ | **A** | |
| N-09 | **Timezone en birthDate**: fecha calculada en UTC vs JVM local puede cruzar un día | Edge case | ❌ | **A** | `LocalDate.now()` toma la timezone del JVM. En Docker el JVM puede estar en UTC mientras la lógica espera hora local. Un niño nacido justo al límite puede pasar o fallar según timezone. |
| N-10 | MEDICO intenta empadronar → 403 | RBAC | ❌ | **C** | |
| N-11 | SUPERVISOR intenta empadronar → 403 | RBAC | ❌ | **C** | |
| N-12 | READONLY intenta empadronar → 403 | RBAC | ❌ | **C** | |
| N-13 | ADMIN puede empadronar → 201 | RBAC | ❌ | **A** | |
| N-14 | `firstName` null → 400 | Validación | ❌ | **M** | |
| N-15 | `sex = "X"` → 400 | Validación | ❌ | **M** | |
| N-16 | `sex = "MALE"` (string largo) → 400 | Validación | ❌ | **M** | CHAR(1) en DB causaría truncamiento o error de constraint. |
| N-17 | DNI duplicado → ¿409 o acepta sin unicidad? | Diseño | ❌ | **M** | No hay `UNIQUE` visible en V002 para `dni_nino`. Dos niños con mismo DNI pueden crearse. |
| N-18 | `codigoNino` generado es único en inserciones concurrentes | Concurrencia | ❌ | **M** | Si el generador no usa secuencias DB, puede colisionar bajo carga. |
| N-19 | IT completo con PostgreSQL real (Testcontainers) | IT | ❌ | **A** | **Ningún test de integración existe en ms-patient.** Todo es unitario con mocks. |

---

### 2.2 `GET /api/v1/ninos`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| GN-01 | PROMOTOR solo ve sus propios niños | RBAC row-level | ✅ | — | Unit. Sin IT. |
| GN-02 | Otros roles ven todos los niños | RBAC | ✅ | — | Unit. |
| GN-03 | PROMOTOR + `search` solo devuelve sus niños | RBAC+Filter | ❌ | **A** | Si `ChildSpecs.search()` no aplica filtro de promotorId correctamente con search combinado, un PROMOTOR puede ver niños de otro. |
| GN-04 | READONLY puede acceder → 200 | RBAC | ❌ | **M** | |
| GN-05 | `search` con caracteres especiales `%`, `_` → no hay SQL injection | Seguridad | ❌ | **M** | JPA Specification debería usar bind params; si usa `LIKE '%' + param + '%'` sin escapar `%_`, el usuario puede hacer búsquedas arbitrarias en la tabla. |
| GN-06 | `comunidad` filter funciona | Funcional | ❌ | **M** | |
| GN-07 | Resultado vacío → `{"content": [], "totalElements": 0}`, no 404 | Contrato | ❌ | **M** | |
| GN-08 | IT con PostgreSQL real | IT | ❌ | **A** | |

---

### 2.3 `GET /api/v1/ninos/{id}`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| ON-01 | PROMOTOR accede a niño **de otro promotor** via UUID conocido → 403/404 | **IDOR** | ❌ | **C** | `BuscarNinosUseCase` aplica filtro de `promotorId` en la búsqueda paginada. Pero `ObtenerNinoUseCase` (GET por id) puede que no aplique el mismo filtro. Si solo hace `findById(id)`, cualquier PROMOTOR puede obtener datos clínicos de cualquier niño. **Vulnerabilidad IDOR de alta gravedad.** |
| ON-02 | UUID no encontrado → 404 | Error | ❌ | **A** | |
| ON-03 | UUID malformado → 400 | Validación | ❌ | **M** | |
| ON-04 | `NinoDetalleDTO` contiene guardianes y datos de hogar | Contrato | ❌ | **M** | |

---

### 2.4 `GET /api/v1/ninos/{id}/contexto-ia`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| CI-01 | MEDICO puede acceder → 200 | Happy path | ❌ | **A** | **Cero tests.** Ni unitario ni IT. |
| CI-02 | PROMOTOR → 403 | RBAC | ❌ | **C** | |
| CI-03 | Niño sin clasificaciones IA → ¿200 con lista vacía o 404? | Edge case | ❌ | **A** | Comportamiento indefinido. |
| CI-04 | UUID no encontrado → 404 | Error | ❌ | **A** | |

---

### 2.5 `PUT /api/v1/ninos/{id}`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| UN-01 | PROMOTOR actualiza niño propio → 200 | Happy path | ❌ | **A** | |
| UN-02 | MEDICO intenta actualizar → 403 | RBAC | ❌ | **C** | |
| UN-03 | READONLY intenta actualizar → 403 | RBAC | ❌ | **C** | |
| UN-04 | UUID no encontrado → 404 | Error | ❌ | **A** | |
| UN-05 | PROMOTOR actualiza niño de otro promotor → 403 (IDOR) | IDOR | ❌ | **C** | Mismo riesgo que ON-01. |
| UN-06 | ¿`birthDate` puede actualizarse? | Diseño | ❌ | **M** | Cambiar fecha de nacimiento de un niño ya clasificado puede invalidar clasificaciones previas. |

---

### 2.6 `POST /api/v1/visitas`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| V-01 | PROMOTOR registra visita → 201 | Happy path | ✅ | — | Unit. |
| V-02 | `visitDate` null → usa fecha actual | Edge case | ✅ | — | |
| V-03 | `childId` no existe → ¿404 o error DB? | Error | ❌ | **A** | Si no se valida existencia del niño antes de INSERT, la FK constraint de DB dispara y puede causar 500 en lugar de 404. |
| V-04 | `visitDate` en futuro → ¿aceptado? | Regla negocio | ❌ | **M** | No hay constraint explícita. Un promotor podría registrar visitas futuras. |
| V-05 | MEDICO intenta registrar visita → 403 | RBAC | ❌ | **C** | |
| V-06 | PROMOTOR para niño de otro promotor → 403 | RBAC/IDOR | ❌ | **C** | |
| V-07 | Doble visita mismo niño mismo día → ¿permitido? | Regla negocio | ❌ | **M** | No hay `UNIQUE(child_id, visit_date)`. Dos visitas el mismo día son posibles. |
| V-08 | IT con PostgreSQL real | IT | ❌ | **A** | |

---

### 2.7 `PUT /api/v1/visitas/{id}/completar`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| CV-01 | Completar visita PENDIENTE → PENDIENTE_IA + OutboxEvent | Happy path | ✅ | — | Unit. |
| CV-02 | Visita no encontrada → excepción | Error | ✅ | — | Unit. |
| CV-03 | Transición de estado inválida → excepción | Error | ✅ | — | Unit. |
| CV-04 | Visita ya en `PENDIENTE_IA` → 409 | Estado | ❌ | **A** | |
| CV-05 | Visita ya en `COMPLETADO` → 409 | Estado | ❌ | **A** | |
| CV-06 | `weightKg = 0` → ¿aceptado? | Validación | ❌ | **A** | Sin constraint, `0` kg puede persistirse y afectar clasificaciones IA. |
| CV-07 | `weightKg` negativo → 400 | Validación | ❌ | **A** | |
| CV-08 | `weightKg = 150` kg (irrealista para niño de 6-36 meses) → ¿aceptado? | Validación | ❌ | **M** | Sin rango máximo, cualquier valor positivo persiste. |
| CV-09 | `heightCm = 0` → 400 | Validación | ❌ | **A** | |
| CV-10 | `heightCm` negativo → 400 | Validación | ❌ | **A** | |
| CV-11 | **Concurrencia**: dos requests simultáneos al mismo visitId → race condition en transición de estado | Concurrencia | ❌ | **A** | Sin `@Version` (optimistic locking) ni `SELECT FOR UPDATE`, dos threads pueden leer estado `PENDIENTE` al mismo tiempo, ambos transicionan a `PENDIENTE_IA`, y se insertan dos `OutboxEvent` para la misma visita → IA procesada dos veces. |
| CV-12 | OutboxEvent insertado en la misma transacción (atomicidad) | Transaccional | ❌ | **A** | Unit test mockea el repo. Sin IT no se verifica que INSERT visit y INSERT outbox son atómicos. |
| CV-13 | IT completo con PostgreSQL real | IT | ❌ | **A** | |

---

### 2.8 `POST /api/v1/visitas/sync`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| S-01 | Batch todo éxito → 207 `{created: N, errors: []}` | Happy path | ✅ | — | Unit. |
| S-02 | Item con `syncUuid` duplicado → error en ese ítem, otros continúan | Idempotencia | ✅ | — | Unit. |
| S-03 | Item con error genérico → ese ítem falla, resto continúa | Tolerancia | ✅ | — | Unit. |
| S-04 | Batch vacío `{items: []}` → ¿207 vacío o 400? | Edge case | ❌ | **M** | Comportamiento indefinido. `items` null podría causar NPE. |
| S-05 | `syncUuid` en formato inválido (no UUID) → error del ítem o 400 global | Validación | ❌ | **A** | Si `syncUuid` es campo requerido con `@NotNull @Pattern`, falla a nivel request. Si no tiene validación, llega al repo y falla el UNIQUE constraint → 500. |
| S-06 | `syncUuid` null en un ítem → error del ítem, no del request completo | Validación | ❌ | **M** | |
| S-07 | `childId` inexistente en ítem → manejo graceful en 207 | Error | ❌ | **A** | FK violation no capturada puede propagarse como error inesperado. |
| S-08 | Misma `syncUuid`, datos distintos (distinto child) → rechazado como DUPLICATE | Idempotencia | ❌ | **A** | El check es `existsBySyncUuid` — no compara los datos. Idempotencia correcta, pero el comportamiento debe documentarse y testearse. |
| S-09 | Batch de 500 ítems → performance / timeout | Performance | ❌ | **B** | Sin límite en `items`, el procesamiento secuencial con `REQUIRES_NEW` puede exceder el timeout de gateway Nginx (60s por defecto). |
| S-10 | Shape de respuesta 207 con detalle de errores | Contrato | ❌ | **M** | |
| S-11 | **PROPAGATION.REQUIRES_NEW**: Item N falla → ítems 1..N-1 ya commiteados, N+1..fin continúan | Transaccional | ❌ | **A** | Unit test lo verifica con mocks; sin IT no se garantiza el comportamiento real de PostgreSQL. |

---

### 2.9 `POST /api/v1/visitas/{id}/imagen`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| I-01 | Upload con IA disponible → 201 con imageId | Happy path | ✅ | — | Unit. |
| I-02 | Upload con IA caída (circuit breaker) → 201 con estado pendiente | Circuit breaker | ✅ | — | Unit. |
| I-03 | Sin archivo (MultipartFile ausente o vacío) → 400 | Validación | ❌ | **A** | |
| I-04 | **Archivo muy grande** → ¿413 o OOM? | Seguridad | ❌ | **C** | Sin `spring.servlet.multipart.max-file-size` configurado, Spring Boot acepta hasta 1MB por defecto pero puede aumentarse accidentalmente. Un archivo de 1GB puede causar OOM en el contenedor. |
| I-05 | **Tipo de archivo inválido** (PDF, .exe, .sh) → rechazado | Seguridad | ❌ | **C** | No hay validación de MIME type. Cualquier archivo puede subirse como "imagen de conjuntiva". Un ZIP con exploit podría quedar almacenado en el servidor. |
| I-06 | `visitId` no existe → 404 | Error | ❌ | **A** | |
| I-07 | Visita en estado `COMPLETADO` → ¿permite subir más imágenes? | Regla negocio | ❌ | **M** | |
| I-08 | Múltiples imágenes para misma visita → ¿permitido? | Regla negocio | ❌ | **M** | No hay `UNIQUE(visit_id)` en `ia.conjunctiva_images`. |
| I-09 | `filenameHash` duplicado → ¿409? | Edge case | ❌ | **M** | UNIQUE constraint en DB. Si no se captura, → 500. |
| I-10 | Circuit breaker en estado OPEN: llamadas directas al fallback sin intentar IA | Circuit breaker | ❌ | **M** | Sin test del estado OPEN del CB, el comportamiento tras 5 fallos consecutivos no está verificado. |
| I-11 | IT completo con PostgreSQL real | IT | ❌ | **A** | |

---

### 2.10 `GET /api/v1/visitas/{id}/resultado`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| RV-01 | Visita COMPLETADO con clasificación IA → 200 con `ResultadoIaDTO` | Happy path | ✅ | — | Unit. |
| RV-02 | Visita en estado `PENDIENTE` (sin IA) → ¿404 o 202? | Estado | ❌ | **A** | Comportamiento indefinido. Frontend no sabe si reintentar (202) o asumir error (404). |
| RV-03 | Visita en estado `PENDIENTE_IA` (análisis en curso) → ¿404 o 202? | Estado | ❌ | **A** | |
| RV-04 | `visitId` no encontrado → 404 | Error | ❌ | **A** | |
| RV-05 | IT completo | IT | ❌ | **A** | |

---

### 2.11 `GET /api/v1/visitas/nino/{childId}`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| LV-01 | Listar visitas de niño existente | Happy path | ❌ | **A** | Ningún test. |
| LV-02 | `childId` no existe → ¿404 o `[]`? | Error | ❌ | **M** | Comportamiento indefinido. |
| LV-03 | PROMOTOR viendo visitas de niño de otro promotor → ¿403 o 200? | RBAC/IDOR | ❌ | **C** | |

---

### 2.12 `POST /api/v1/derivaciones`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| D-01 | `RiskClassifiedEvent(ALTO)` → derivación creada automáticamente | Evento | ✅ | — | Unit. |
| D-02 | `RiskClassifiedEvent(BAJO/MODERADO)` → no crea derivación | Evento | ✅ | — | Unit. |
| D-03 | Creación manual via API por MEDICO → 201 | Happy path | ❌ | **A** | Nunca testeado el endpoint directamente. |
| D-04 | PROMOTOR intenta crear manualmente → 403 | RBAC | ❌ | **C** | |
| D-05 | Derivación duplicada para misma visita (automática + manual) → ¿409? | Duplicado | ❌ | **M** | |
| D-06 | `visitId` no existe → 404 | Error | ❌ | **A** | |

---

### 2.13 `PUT /api/v1/derivaciones/{id}/atender`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| AD-01 | Atender derivación PENDIENTE → ATENDIDO | Happy path | ✅ | — | Unit. |
| AD-02 | Derivación ya ATENDIDO → ¿idempotente 200 o 409? | Estado | ❌ | **A** | Comportamiento indefinido puede causar operaciones duplicadas. |
| AD-03 | Derivación CANCELADO → no puede atenderse → 422 | Estado | ❌ | **A** | |
| AD-04 | PROMOTOR intenta atender → 403 | RBAC | ❌ | **C** | |
| AD-05 | `id` no encontrado → 404 | Error | ❌ | **A** | |
| AD-06 | `attendedAt` se asigna automáticamente a `now()` | Funcional | ❌ | **M** | |

---

### 2.14 `GET /api/v1/derivaciones` y `GET /api/v1/derivaciones/nino/{childId}`

| # | Escenario | Tipo | Existe | Prioridad |
|---|---|---|---|---|
| LD-01 | Listar con filtro `?status=PENDIENTE` | Funcional | ❌ | **A** |
| LD-02 | Listar sin filtro → todos los estados | Funcional | ❌ | **M** |
| LD-03 | PROMOTOR intenta listar `/derivaciones` → 403 | RBAC | ❌ | **C** |
| LD-04 | Por niño: PROMOTOR puede ver → 200 | RBAC | ❌ | **M** |
| LD-05 | `childId` sin derivaciones → `[]` no 404 | Edge case | ❌ | **M** |

---

### 2.15 `GET /api/v1/ubigeo/*`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| UB-01 | Sin auth → 401 | Seguridad | ❌ | **A** | `@PreAuthorize("isAuthenticated()")` en clase pero sin test. |
| UB-02 | Departamentos → lista completa (25 deptos Perú) | Funcional | ❌ | **M** | Seed V006 tiene ~2000 distritos; si la carga es lenta, endpoint puede ser lento sin cache. |
| UB-03 | `/provincias?dep=15` → provincias de Lima | Funcional | ❌ | **M** | |
| UB-04 | `/provincias` sin param `dep` → ¿400 o lista vacía? | Validación | ❌ | **M** | |
| UB-05 | `/distritos?prov=1501` → distritos de Lima | Funcional | ❌ | **M** | |
| UB-06 | `dep` inexistente → lista vacía, no error | Edge case | ❌ | **B** | |

---

### 2.16 `GET /api/v1/reportes/zona` y `/tendencia`

| # | Escenario | Tipo | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|---|
| RE-01 | ADMIN: `/reportes/zona` → 200 | Happy path | ✅ | — | Unit con JdbcTemplate mock. Sin IT. |
| RE-02 | SUPERVISOR: `/reportes/zona` → 200 | RBAC | ❌ | **A** | |
| RE-03 | MEDICO: `/reportes/zona` → 403 | RBAC | ❌ | **C** | El sprint doc lista `/tendencia` como accesible para MEDICO pero no `/zona`. Nunca testeado. |
| RE-04 | MEDICO: `/reportes/tendencia` → 200 | RBAC | ❌ | **A** | |
| RE-05 | `desde > hasta` → ¿resultado vacío o 400? | Validación | ❌ | **M** | |
| RE-06 | Formato de fecha inválido `"2026/01/01"` → 400 | Validación | ❌ | **A** | Spring `@DateTimeFormat(iso=ISO.DATE)` puede lanzar `MethodArgumentTypeMismatchException`. Mapeo a 400 no verificado. |
| RE-07 | `desde` o `hasta` ausente → ¿400? | Validación | ❌ | **M** | |
| RE-08 | **IT con PostgreSQL real**: query cross-schema `clinical.visits LEFT JOIN ia.risk_classifications` | IT | ❌ | **C** | El usuario `java_app` tiene SELECT en schema `ia` (otorgado en V001). Si en algún entorno los grants no se aplicaron correctamente, la query falla en producción. Unit test usa JdbcTemplate mock y nunca ejecuta contra DB real. |
| RE-09 | SQL injection en `?comunidad=` param | Seguridad | ❌ | **M** | JdbcTemplate usa `?` placeholders. Seguro por diseño pero no probado. |

---

## 3. Seguridad Transversal

### 3.1 Blacklist JWT — Brecha entre servicios

| # | Hallazgo | Prioridad | Detalle |
|---|---|---|---|
| SEC-01 | **Token revocado válido en ms-patient** | **C** | ms-anemiaguard agrega el JTI a `token_blacklist` en logout. ms-patient verifica firma HMAC pero **no consulta** la blacklist. Un usuario que hace logout puede seguir realizando operaciones en ms-patient (registrar visitas, subir imágenes) hasta que el token expire (hasta 8 horas). No hay test que demuestre conscientemente este comportamiento. Recomendación: al menos un test que documente explícitamente la brecha. |
| SEC-02 | **Usuario eliminado sigue activo en ms-patient** | **C** | Relacionado con DU-03. Igual que SEC-01 pero más permanente. |

### 3.2 CORS

| # | Hallazgo | Prioridad | Detalle |
|---|---|---|---|
| SEC-03 | CORS no configurado explícitamente | **A** | Spring Boot 3 por defecto bloquea CORS cross-origin. El frontend Next.js en `localhost:3001` y la app Flutter necesitan que CORS esté configurado. Sin test, el comportamiento en producción es incierto. Si se configuró `allowedOrigins("*")` como atajo, es un problema de seguridad. |

### 3.3 Headers de seguridad

| # | Hallazgo | Prioridad | Detalle |
|---|---|---|---|
| SEC-04 | `X-Company-Id` y `X-User-Id` no validados | **M** | CLAUDE.md dice que son obligatorios en endpoints protegidos. Ningún filtro valida su presencia ni su coherencia con el JWT. |
| SEC-05 | `X-Request-Id` propagación no verificada en IT | **B** | Nginx lo genera; ms-patient lo propaga al MDC. Ningún test verifica que el header llega en la respuesta al cliente. |

### 3.4 Vulnerabilidades de validación de entrada

| # | Hallazgo | Prioridad | Detalle |
|---|---|---|---|
| SEC-06 | Tipo de archivo en imagen de conjuntiva no validado | **C** | I-05 detallado arriba. Crítico porque el servidor almacena el archivo. |
| SEC-07 | Tamaño de archivo no limitado | **C** | I-04 detallado arriba. |
| SEC-08 | Parámetros de búsqueda `%` y `_` en LIKE no escapados | **M** | GN-05 detallado arriba. |

---

## 4. RBAC — Matriz de cobertura real vs esperada

La matriz del sprint doc define los permisos. La cobertura actual de tests de RBAC:

| Endpoint | PROMOTOR | MEDICO | SUPERVISOR | ADMIN | READONLY | Cobertura tests |
|---|---|---|---|---|---|---|
| `POST /ninos` | ✅ (permitido, unit) | ❌ (403, sin test) | ❌ (403, sin test) | ❌ (201, sin test) | ❌ (403, sin test) | **20%** |
| `GET /ninos` | ✅ (row-level, unit) | ❌ (sin test) | ❌ (sin test) | ❌ (sin test) | ❌ (sin test) | **20%** |
| `POST /visitas` | ✅ (unit) | ❌ (403, sin test) | ❌ (sin test) | ❌ (sin test) | ❌ (sin test) | **20%** |
| `POST /visitas/sync` | ✅ (unit) | ❌ | ❌ | ❌ | ❌ | **20%** |
| `POST /visitas/{id}/imagen` | ✅ (unit) | ❌ | ❌ | ❌ | ❌ | **20%** |
| `GET /admin/users` | N/A | N/A | N/A | ❌ (IT sin auth, sin con auth) | N/A | **~10%** |
| `POST /admin/users` | N/A | N/A | N/A | ❌ | N/A | **0%** |
| `GET /reportes/zona` | N/A | ❌ (403) | ❌ | ❌ (200) | N/A | **0%** |
| `POST /derivaciones` | ❌ (403) | ❌ (201) | ❌ | ❌ | ❌ | **0%** |

**Cobertura RBAC total estimada: < 15%**

---

## 5. Patrones técnicos — Gaps de cobertura

### 5.1 Outbox Pattern

| # | Escenario | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|
| OB-01 | `OutboxPublisher` publica eventos pendientes | ✅ Unit | — | |
| OB-02 | `OutboxPublisher` maneja error por evento sin cancelar los demás | ✅ Unit | — | |
| OB-03 | **Atomicidad**: INSERT visit + INSERT outbox en una sola transacción | ❌ IT | **A** | Sin IT, no se verifica que si el INSERT de outbox falla, el INSERT de visit también revierte. |
| OB-04 | **Double-publish**: dos ejecuciones del scheduler antes del UPDATE `published_at` | ❌ IT | **A** | Race condition: si dos hilos del scheduler leen los mismos eventos no publicados antes de que el primero los marque, ambos publican el mismo evento a Redis → la IA procesa dos veces la misma visita. |
| OB-05 | **IT con Redis real**: publisher envía al stream `ia.jobs` correctamente | ❌ IT | **A** | Único test es unitario. El XADD a Redis no está probado contra Redis real. |

### 5.2 IaResultConsumer / IaRecordProcessor (sin ningún test)

| # | Escenario | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|
| IRC-01 | Consumer lee de `ia.results` y actualiza visita a `COMPLETADO` | ❌ | **A** | **Gap documentado en Sprint 1. El código de producción no tiene cobertura alguna.** |
| IRC-02 | `XACK` emitido solo tras procesamiento exitoso | ❌ | **A** | Si el procesamiento falla y XACK no se emite, el mensaje queda `pending`. La próxima ejecución lo reintenta. El procesamiento debe ser idempotente. Sin test. |
| IRC-03 | Mensaje con `visitId` inexistente en `ia.results` → manejo graceful | ❌ | **A** | `IaRecordProcessor.processRecord()` podría lanzar NPE o excepción no capturada que mata el consumer. |
| IRC-04 | Mensaje malformado (JSON inválido) en stream → skip y XACK | ❌ | **A** | "Poison pill" — un mensaje malformado puede bloquear el consumer group indefinidamente si no se maneja. |
| IRC-05 | Consumer group re-creado tras restart de Redis | ❌ | **M** | El código maneja `BUSYGROUP` exception. Sin test de recuperación. |
| IRC-06 | `RiskClassifiedEvent(ALTO)` publicado → `CrearDerivacionUseCase` escucha | ✅ Unit | — | Unit test existe. Sin IT con flujo real desde Redis. |
| IRC-07 | `corrected_hb_gdl` columna generada (V005) calculada correctamente | ❌ | **M** | La fórmula MINSA de corrección por altitud está implementada como columna GENERATED en PostgreSQL. Nunca ha sido verificada con valores reales contra la fórmula de referencia. |

### 5.3 Circuit Breaker (Resilience4j)

| # | Escenario | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|
| CB-01 | IA disponible → llamada directa | ✅ Unit | — | |
| CB-02 | IA caída → fallback devuelve `enPendiente()` | ✅ Unit/WireMock | — | |
| CB-03 | IA responde con 500 repetidamente → CB abre | ❌ | **M** | `IaServiceAdapterWireMockTest` prueba timeout individual pero no 5 fallos consecutivos que abren el CB. |
| CB-04 | CB en estado OPEN → nuevas llamadas van directo al fallback sin tocar IA | ❌ | **M** | |
| CB-05 | CB en estado HALF-OPEN → próxima llamada exitosa cierra el CB | ❌ | **B** | |
| CB-06 | Métricas del CB disponibles en `/actuator` | ❌ | **B** | |

### 5.4 Rate Limiting (Bucket4j + Caffeine)

| # | Escenario | Existe | Prioridad | Bug potencial |
|---|---|---|---|---|
| RL-01 | 5 intentos → ok, 6° → 429 | ❌ | **C** | `RateLimitingFilter` no tiene test de ningún tipo. |
| RL-02 | `Retry-After` header correcto | ❌ | **M** | |
| RL-03 | IP diferente → bucket separado | ❌ | **M** | |
| RL-04 | Requests concurrentes desde misma IP (thread safety) | ❌ | **A** | Caffeine es thread-safe pero la secuencia read-decrement-write de Bucket4j necesita verificarse. |
| RL-05 | Rate limit aplica solo a `/api/v1/auth/login`, no a `/api/v1/auth/refresh` | ❌ | **M** | Si `RateLimitingFilter` tiene bug en el path check, puede aplicarse a otros endpoints o no aplicarse al login. |

---

## 6. Gaps de integración (IT) — Resumen consolidado

| Categoría | Tests IT actuales | Tests IT pendientes |
|---|---|---|
| ms-anemiaguard auth flow | `AuthControllerIT` (4 tests, Testcontainers PostgreSQL) | Login → logout → reuso; rate limiting end-to-end; RBAC admin endpoints |
| ms-anemiaguard admin CRUD | 0 | Create/Update/Delete/Roles completo |
| ms-patient ninos | 0 | Empadronamiento, RBAC, IDOR GET por ID |
| ms-patient visitas | 0 | Registro, completar, sync batch con PostgreSQL real |
| ms-patient imágenes | 0 | Upload, validación MIME, circuit breaker |
| ms-patient derivaciones | 0 | CRUD completo, atender |
| ms-patient reportes | 0 | Query cross-schema con PostgreSQL real |
| Redis + Outbox | 0 | OutboxPublisher XADD, IaResultConsumer XREADGROUP/XACK |
| Flujo end-to-end | 0 | Login → empadronar → visita → imagen → resultado IA |

---

## 7. Top 10 hallazgos por impacto

| Ranking | ID | Descripción | Prioridad |
|---|---|---|---|
| 1 | ON-01 / UN-05 / LV-03 | **IDOR en endpoints de niños/visitas por UUID**: PROMOTOR puede acceder o modificar datos de niños/visitas de otros promotores si conoce el UUID. | **CRÍTICO** |
| 2 | SEC-01 / DU-03 | **Tokens revocados y usuarios eliminados siguen activos en ms-patient** hasta expiración del JWT (8 horas). | **CRÍTICO** |
| 3 | R-03 | **Access token usable como refresh token** si `JwtTokenProvider` no verifica claim `type=refresh`. | **CRÍTICO** |
| 4 | I-04 / I-05 | **Sin límite de tamaño ni validación de tipo MIME en upload de imágenes**. Riesgo de OOM o almacenamiento de archivos maliciosos. | **CRÍTICO** |
| 5 | RL-01 | **Rate limiting sin ningún test**. No se sabe si los 5 intentos/15min funcionan realmente. | **CRÍTICO** |
| 6 | IRC-01..04 | **IaResultConsumer sin test alguno**. El componente que actualiza visitas a COMPLETADO y crea derivaciones automáticas nunca fue probado. | **ALTO** |
| 7 | CV-11 | **Race condition en `completar visita`**: sin optimistic locking, dos requests concurrentes pueden publicar dos eventos Outbox para la misma visita. | **ALTO** |
| 8 | RE-08 | **Query cross-schema de reportes sin IT**. Los permisos de `java_app` sobre schema `ia` no están verificados con PostgreSQL real. | **ALTO** |
| 9 | OB-04 | **Double-publish en OutboxPublisher**: sin bloqueo en el scheduler, el mismo evento puede publicarse dos veces a Redis. | **ALTO** |
| 10 | N-09 / L-11 | **Timezone y case-sensitivity**: `LocalDate.now()` en Docker (UTC) puede invalidar fechas de niños legítimas; emails en mayúsculas pueden impedir login. | **ALTO** |

---

## 8. Métricas de cobertura estimada

| Dimensión | ms-anemiaguard | ms-patient | Total |
|---|---|---|---|
| Endpoints con al menos 1 test de happy path | 3/9 (33%) | 5/20 (25%) | ~28% |
| Endpoints con test de RBAC | 1/9 (11%) | 2/20 (10%) | ~10% |
| Endpoints con test de validación de entrada | 2/9 (22%) | 3/20 (15%) | ~17% |
| Endpoints con IT (Testcontainers) | 1/9 (11%) | **0/20 (0%)** | ~5% |
| Escenarios de seguridad cubiertos | 2/10 (~20%) | 1/15 (~7%) | ~12% |
| Patrones técnicos con IT | 0/4 (0%) | 0/5 (0%) | **0%** |

**Cobertura IT de ms-patient: 0%** — todos los tests son unitarios con mocks. El sistema puede funcionar en producción con bugs ocultos en la capa de persistencia, el outbox, las transiciones de estado y los queries cross-schema.

---

*Informe generado: 2026-07-07 — AnemiaGuard v2 Sprint 1+2 QA Senior Audit*
