# ms-auth — Diseño, Arquitectura y Lógica de Negocio

Sistema de autenticación personal construido con arquitectura hexagonal (Ports & Adapters), Java 17, Spring Boot 3.3.0. Dos contextos acotados en un mismo deployable: **auth** (autenticación e identidad) y **person** (datos personales).

---

## Tabla de Contenidos

1. [Estructura del Proyecto](#1-estructura-del-proyecto)
2. [Migraciones Flyway](#2-migraciones-flyway)
3. [Contexto Auth — Dominio](#3-contexto-auth--dominio)
4. [Contexto Auth — Application Layer](#4-contexto-auth--application-layer)
5. [Contexto Auth — Infrastructure](#5-contexto-auth--infrastructure)
6. [Contexto Person](#6-contexto-person)
7. [Flujos de Negocio Detallados](#7-flujos-de-negocio-detallados)
8. [Seguridad](#8-seguridad) — incl. [8.3 Sistema de Roles y Permisos Granular](#83-sistema-de-roles-y-permisos-granular)
9. [Logging Layer](#9-logging-layer)
10. [Tests](#10-tests)
11. [Mejoras Pendientes](#11-mejoras-pendientes)

---

## 1. Estructura del Proyecto

```
ms-auth/
├── pom.xml
├── ms-auth-design.md                        ← este archivo
└── src/
    ├── main/
    │   ├── java/com/example/
    │   │   │
    │   │   ├── auth/                        ← BOUNDED CONTEXT: Auth
    │   │   │   ├── MsAuthApplication.java
    │   │   │   │
    │   │   │   ├── domain/
    │   │   │   │   ├── model/
    │   │   │   │   │   ├── User.java
    │   │   │   │   │   ├── UserStatus.java
    │   │   │   │   │   ├── OAuthAccount.java
    │   │   │   │   │   ├── AuthTokenPair.java
    │   │   │   │   │   ├── LoginSession.java
    │   │   │   │   │   └── ApiErrorEvent.java
    │   │   │   │   └── exception/
    │   │   │   │       ├── UserNotFoundException.java
    │   │   │   │       ├── EmailAlreadyExistsException.java
    │   │   │   │       ├── UsernameAlreadyExistsException.java
    │   │   │   │       ├── InvalidCredentialsException.java
    │   │   │   │       ├── AccountNotActiveException.java
    │   │   │   │       ├── TokenNotFoundException.java
    │   │   │   │       └── TokenExpiredException.java
    │   │   │   │
    │   │   │   ├── application/
    │   │   │   │   ├── port/
    │   │   │   │   │   ├── input/
    │   │   │   │   │   │   ├── ManageAuthUseCase.java
    │   │   │   │   │   │   ├── ManageUserUseCase.java
    │   │   │   │   │   │   └── QueryLoginHistoryUseCase.java
    │   │   │   │   │   └── output/
    │   │   │   │   │       ├── UserRepositoryPort.java
    │   │   │   │   │       ├── OAuthAccountRepositoryPort.java
    │   │   │   │   │       ├── RefreshTokenRepositoryPort.java
    │   │   │   │   │       ├── PasswordResetTokenRepositoryPort.java
    │   │   │   │   │       ├── EmailVerificationRepositoryPort.java
    │   │   │   │   │       ├── RoleRepositoryPort.java
    │   │   │   │   │       ├── LoginSessionRepositoryPort.java
    │   │   │   │   │       ├── ApiErrorRepositoryPort.java
    │   │   │   │   │       ├── AuditPort.java
    │   │   │   │   │       ├── EmailPort.java
    │   │   │   │   │       └── TokenPort.java
    │   │   │   │   ├── command/
    │   │   │   │   │   ├── UserRegistrationCommand.java
    │   │   │   │   │   ├── CompleteProfileCommand.java
    │   │   │   │   │   └── UserUpdateCommand.java
    │   │   │   │   └── service/
    │   │   │   │       ├── AuthService.java
    │   │   │   │       ├── UserService.java
    │   │   │   │       └── LoginHistoryService.java
    │   │   │   │
    │   │   │   └── infrastructure/
    │   │   │       ├── config/
    │   │   │       │   ├── SecurityConfig.java
    │   │   │       │   ├── JwtAuthenticationFilter.java
    │   │   │       │   ├── PendingProfileFilter.java
    │   │   │       │   ├── OAuthSuccessHandler.java
    │   │   │       │   └── OAuthUserService.java
    │   │   │       ├── inbound/rest/
    │   │   │       │   ├── AuthController.java
    │   │   │       │   ├── UserController.java
    │   │   │       │   ├── LoginHistoryController.java
    │   │   │       │   ├── GlobalExceptionHandler.java
    │   │   │       │   └── dto/
    │   │   │       │       ├── RegisterRequest.java
    │   │   │       │       ├── LoginRequest.java
    │   │   │       │       ├── RefreshTokenRequest.java
    │   │   │       │       ├── ForgotPasswordRequest.java
    │   │   │       │       ├── ResetPasswordRequest.java
    │   │   │       │       ├── VerifyEmailRequest.java
    │   │   │       │       ├── CompleteProfileRequest.java
    │   │   │       │       ├── UpdateUserRequest.java
    │   │   │       │       ├── ChangePasswordRequest.java
    │   │   │       │       ├── TokenResponse.java
    │   │   │       │       ├── UserResponse.java
    │   │   │       │       ├── LoginHistoryResponse.java
    │   │   │       │       └── ApiErrorResponse.java
    │   │   │       └── outbound/persistence/
    │   │   │           ├── entity/
    │   │   │           │   ├── BaseEntity.java
    │   │   │           │   ├── UserJpaEntity.java
    │   │   │           │   ├── OAuthAccountJpaEntity.java
    │   │   │           │   ├── RefreshTokenJpaEntity.java
    │   │   │           │   ├── PasswordResetTokenJpaEntity.java
    │   │   │           │   ├── EmailVerificationJpaEntity.java
    │   │   │           │   ├── RoleJpaEntity.java
    │   │   │           │   ├── UserRoleJpaEntity.java
    │   │   │           │   ├── UserRoleId.java
    │   │   │           │   ├── AuditLogJpaEntity.java
    │   │   │           │   ├── LoginSessionJpaEntity.java
    │   │   │           │   └── ApiErrorJpaEntity.java
    │   │   │           ├── repository/
    │   │   │           │   ├── UserJpaRepository.java
    │   │   │           │   ├── OAuthAccountJpaRepository.java
    │   │   │           │   ├── RefreshTokenJpaRepository.java
    │   │   │           │   ├── PasswordResetTokenJpaRepository.java
    │   │   │           │   ├── EmailVerificationJpaRepository.java
    │   │   │           │   ├── RoleJpaRepository.java
    │   │   │           │   ├── UserRoleJpaRepository.java
    │   │   │           │   ├── LoginSessionJpaRepository.java
    │   │   │           │   └── ApiErrorJpaRepository.java
    │   │   │           └── adapter/
    │   │   │               ├── UserRepositoryAdapter.java
    │   │   │               ├── OAuthAccountRepositoryAdapter.java
    │   │   │               ├── RefreshTokenRepositoryAdapter.java
    │   │   │               ├── PasswordResetTokenRepositoryAdapter.java
    │   │   │               ├── EmailVerificationRepositoryAdapter.java
    │   │   │               ├── RoleRepositoryAdapter.java
    │   │   │               ├── LoginSessionRepositoryAdapter.java
    │   │   │               ├── ApiErrorRepositoryAdapter.java
    │   │   │               ├── AuditRepositoryAdapter.java
    │   │   │               └── JwtAdapter.java
    │   │   │
    │   │   └── person/                      ← BOUNDED CONTEXT: Person
    │   │       ├── domain/
    │   │       │   ├── model/
    │   │       │   │   ├── Person.java
    │   │       │   │   ├── DocumentType.java
    │   │       │   │   └── Gender.java
    │   │       │   └── exception/
    │   │       │       └── PersonNotFoundException.java
    │   │       ├── application/
    │   │       │   ├── port/
    │   │       │   │   ├── input/ManagePersonUseCase.java
    │   │       │   │   └── output/PersonRepositoryPort.java
    │   │       │   └── service/PersonService.java
    │   │       └── infrastructure/
    │   │           ├── inbound/rest/
    │   │           │   ├── PersonController.java
    │   │           │   └── dto/
    │   │           │       ├── CreatePersonRequest.java
    │   │           │       ├── UpdatePersonRequest.java
    │   │           │       └── PersonResponse.java
    │   │           └── outbound/persistence/
    │   │               ├── entity/PersonJpaEntity.java
    │   │               ├── repository/PersonJpaRepository.java
    │   │               └── adapter/PersonRepositoryAdapter.java
    │   │
    │   └── resources/
    │       ├── application.yml
    │       └── db/migration/
    │           ├── V1__init_login_schema.sql
    │           ├── V2__seed_roles_and_permissions.sql
    │           ├── V3__add_persons_table.sql
    │           ├── V4__add_country_ubigeo_to_persons.sql
    │           ├── V5__add_username_to_users.sql
    │           ├── V6__add_logging_tables.sql
    │           └── V7__add_role_manager_rename_superadmin.sql
    │
    └── test/
        └── java/com/example/
            ├── auth/
            │   ├── application/service/
            │   │   ├── AuthServiceTest.java
            │   │   ├── UserServiceTest.java
            │   │   └── LoginHistoryServiceTest.java
            │   ├── infrastructure/inbound/rest/
            │   │   ├── AuthControllerTest.java
            │   │   └── UserControllerTest.java
            │   └── infrastructure/outbound/persistence/
            │       └── UserRepositoryAdapterIT.java
            ├── person/
            │   ├── application/service/
            │   │   └── PersonServiceTest.java
            │   ├── infrastructure/inbound/rest/
            │   │   └── PersonControllerTest.java
            │   └── infrastructure/outbound/persistence/
            │       └── PersonRepositoryAdapterIT.java
            └── architecture/
                └── ArchRulesTest.java
```

---

## 2. Migraciones Flyway

| Versión | Descripción | Tablas / Cambios |
|---------|-------------|------------------|
| **V1** | Schema base del sistema de login | `users`, `oauth_accounts`, `roles`, `permissions`, `role_permissions`, `user_roles`, `refresh_tokens`, `login_attempts`, `password_reset_tokens`, `email_verifications`, `audit_log` |
| **V2** | Seed de roles y permisos iniciales | Inserta `ROLE_USER`, `ROLE_ADMIN`, `ROLE_SUPER_ADMIN` en `roles` (renombrado en V7) |
| **V3** | Tabla de personas | `persons` — todos los campos excepto `first_name` son nullable (soporte para perfiles OAuth parciales) |
| **V4** | Soporte geográfico | `ALTER TABLE persons ADD COLUMN country_code CHAR(2), ubigeo CHAR(6)` |
| **V5** | Username / @handle | `ALTER TABLE users ADD COLUMN username VARCHAR(50) UNIQUE` |
| **V6** | Capa de logging | `login_sessions`, `api_error_log` |
| **V7** | Sistema de 4 roles | Renombra `ROLE_SUPER_ADMIN` → `ROLE_SUPERADMIN`; agrega `ROLE_MANAGER` + permiso `PERSON_MANAGE` |

**Convención de auditoría:** Las tablas con estado mutable extienden `BaseEntity` y tienen los campos `created_at`, `created_by`, `updated_at`, `updated_by`, `deleted_at`, `deleted_by`, `version`. Las tablas append-only (`login_sessions`, `api_error_log`, `audit_log`, `login_attempts`) no los necesitan.

---

## 3. Contexto Auth — Dominio

### 3.1 User (record — 10 campos)

```
id | email | username | name | avatarUrl
status | emailVerified | mfaEnabled | roles | createdAt
```

| Campo | Descripción |
|-------|-------------|
| `email` | Único. Puede ser null para OAuth sin email público |
| `username` | @handle único. Nullable para OAuth. Formato `[a-zA-Z0-9_]{3,30}` |
| `name` | Nombre visible. Al registrarse = username; al completar perfil = firstName |
| `roles` | `Set<String>` con valores `ROLE_USER`, `ROLE_MANAGER`, `ROLE_ADMIN`, `ROLE_SUPERADMIN` |

**Métodos de dominio:**

| Método | Descripción |
|--------|-------------|
| `canLogin()` | `status == ACTIVE \|\| status == PENDING_PROFILE` — `PENDING_VERIFICATION` no puede obtener JWT |
| `isActive()` | `status == ACTIVE` |
| `hasRole(String)` | Consulta el Set de roles |
| `withEmailVerified()` | Nuevo User con `status=PENDING_PROFILE`, `emailVerified=true` |
| `withStatus(UserStatus)` | Nuevo User con el status indicado |
| `withRoles(Set<String>)` | Nuevo User con roles actualizados |

### 3.2 UserStatus

```
PENDING_VERIFICATION ──▶ PENDING_PROFILE ──▶ ACTIVE
                                             ▼
                                    SUSPENDED / DELETED
```

| Estado | Puede hacer login | Descripción |
|--------|:-----------------:|-------------|
| `PENDING_VERIFICATION` | No | Registrado, email pendiente de verificación |
| `PENDING_PROFILE` | Sí | Email verificado, datos personales pendientes |
| `ACTIVE` | Sí | Cuenta completamente operativa |
| `SUSPENDED` | No | Suspendida por administrador |
| `DELETED` | No | Borrado lógico |

### 3.3 AuthTokenPair (record)

```java
record AuthTokenPair(String accessToken, String refreshToken, String tokenType, long expiresIn)
```

`AuthTokenPair.of(access, refresh, expiresIn)` — `tokenType` siempre `"Bearer"`.

### 3.4 Modelos de logging

- `LoginSession(id, userId, email, ipAddress, deviceInfo, occurredAt)` — registro de cada login exitoso.
- `ApiErrorEvent(id, userId, path, method, statusCode, errorCode, message, ipAddress, occurredAt)` — registro de errores del API.

Ambos son records sin lógica de negocio, solo estructuras de transporte.

---

## 4. Contexto Auth — Application Layer

### 4.1 Puertos de Entrada (Use Cases)

#### ManageAuthUseCase
| Método | HTTP | Status | Descripción |
|--------|------|--------|-------------|
| `register(command)` | POST /register | 201 | Crea usuario → envía código 6 dígitos |
| `verifyEmail(email, code)` | POST /verify-email | 204 | Valida código → PENDING_PROFILE |
| `completeProfile(userId, command)` | POST /complete-profile | 204 | Crea Person → ACTIVE |
| `login(email, password, ip, device)` | POST /login | 200 | Autentica → emite tokens |
| `loginWithOAuth(provider, sub, email, name, ip, device)` | — | — | OAuth2 interno |
| `refresh(refreshToken, ip)` | POST /refresh | 200 | Rota refresh token |
| `logout(refreshToken)` | POST /logout | 204 | Revoca refresh token |
| `logoutAll(userId)` | POST /logout-all | 204 | Revoca todos los refresh tokens |
| `forgotPassword(email)` | POST /forgot-password | 202 | Envía enlace de reset |
| `resetPassword(token, newPassword)` | POST /reset-password | 204 | Actualiza contraseña + revoca tokens |

#### ManageUserUseCase
| Método | Descripción |
|--------|-------------|
| `findById(id)` | Busca user por id, 404 si no existe |
| `updateProfile(id, name, avatarUrl, actorId)` | Actualiza campos de perfil |
| `changePassword(id, current, new, actorId)` | Verifica contraseña actual → actualiza hash → **revoca todos los refresh tokens** |
| `assignRole / revokeRole(userId, roleName, actorId)` | Gestión de roles (ADMIN) |
| `linkedAccounts(userId)` | Lista cuentas OAuth vinculadas |
| `unlinkOAuthAccount(userId, provider, actorId)` | Desvincula proveedor (valida que no sea la única forma de acceso) |
| `suspendUser / activateUser(userId, actorId)` | Cambio de status (ADMIN) |

#### QueryLoginHistoryUseCase
| Método | Descripción |
|--------|-------------|
| `getLoginHistory(userId, from, to)` | Historial de logins por rango de fechas |
| `getLastLogin(userId)` | Último inicio de sesión (`Optional<LoginSession>`) |

### 4.2 Puertos de Salida (Output Ports)

| Puerto | Propósito |
|--------|-----------|
| `UserRepositoryPort` | CRUD de usuarios, búsqueda por email / username |
| `OAuthAccountRepositoryPort` | Gestión de cuentas OAuth vinculadas |
| `RefreshTokenRepositoryPort` | CRUD, revocación individual y masiva de refresh tokens |
| `PasswordResetTokenRepositoryPort` | Tokens de reset de contraseña |
| `EmailVerificationRepositoryPort` | Códigos de verificación de email |
| `RoleRepositoryPort` | Consulta de roles, asignación / revocación |
| `PersonRepositoryPort` | Interfaz hacia el contexto Person |
| `LoginSessionRepositoryPort` | Inserción y consulta de sesiones de login |
| `ApiErrorRepositoryPort` | Inserción y consulta de errores del API |
| `AuditPort` | Registro inmutable de acciones del sistema |
| `EmailPort` | Envío de emails: verificación, reset, alerta OAuth |
| `TokenPort` | Generación de JWT, tokens opacos, códigos 6 dígitos, SHA-256 |

#### EmailPort — métodos
```java
void sendEmailVerification(String toEmail, String name, String verificationCode);
void sendPasswordReset(String toEmail, String name, String resetLink);
void sendLoginAlert(String toEmail, String name, String ipAddress, String deviceInfo);
void sendOAuthAccountLinked(String toEmail, String name, String provider);
```

### 4.3 AuthService — Implementación Paso a Paso

#### register()
1. Normaliza email (lowercase + trim).
2. Verifica unicidad de `email` → 409 si existe.
3. Verifica unicidad de `username` → 409 si existe.
4. Hashea contraseña con BCrypt costo 12.
5. Crea `User(status=PENDING_VERIFICATION, emailVerified=false, name=username)`.
6. Persiste User vía `userRepository.save()`.
7. Asigna `ROLE_USER` vía `roleRepository`.
8. Genera código 6 dígitos con `SecureRandom`.
9. SHA-256(código) → persiste en `email_verifications` (TTL 5 minutos).
10. Envía código por email.
11. Registra en `audit_log`.
12. **No crea Person** — ocurre en `completeProfile()`.

#### verifyEmail()
1. Busca User por email → 401 genérico si no existe.
2. Verifica que no esté suspendido → 403.
3. Busca `EmailVerification` activo → 401 si no existe.
4. Verifica expiración → 401 si expiró.
5. Compara SHA-256(code recibido) con `token_hash` → 401 si no coincide.
6. Actualiza User: `user.withEmailVerified()` → `status=PENDING_PROFILE`, `emailVerified=true`.
7. Marca verificación como usada.

#### completeProfile()
1. Busca User por userId → 404 si no existe.
2. Verifica `user.status() == PENDING_PROFILE` → 409 si no (ya completó o no verificó email).
3. Verifica que no exista Person para este userId → 409 si ya existe.
4. Crea `Person(userId, firstName, paternalSurname, maternalSurname, dateOfBirth, countryCode, ubigeo, phone)`.
5. Persiste Person.
6. Actualiza User: `name=firstName`, `status=ACTIVE`.
7. Registra en `audit_log`.

#### login()
1. Busca User por email → 401 genérico si no existe.
2. Verifica `user.canLogin()`:
   - `SUSPENDED` → 403 con `error.auth.account_suspended`
   - `PENDING_VERIFICATION` o `DELETED` → 403 con `error.auth.account_not_active`
3. Compara BCrypt(password, hash) → 401 + audit `LOGIN_FAILED` si no coincide.
4. Genera access token JWT (15 min) + refresh token (UUID×2).
5. SHA-256(refresh) → persiste en `refresh_tokens`.
6. Persiste `LoginSession`.
7. Retorna `AuthTokenPair`.

#### loginWithOAuth()
1. Busca `OAuthAccount` por `(provider, sub)`.
2. **Cuenta OAuth ya existe** → carga User directamente.
3. **No existe** → busca User por email:
   - Encontrado → reutiliza el User existente.
   - No encontrado → crea User nuevo (`status=ACTIVE`, `emailVerified=true`), crea Person parcial con `firstName=providerName`.
4. Verifica que no esté suspendido → 403.
5. Si no existía el `OAuthAccount` → lo crea + llama `emailPort.sendOAuthAccountLinked()` para notificar al usuario.
6. Genera tokens, persiste `LoginSession`, retorna `AuthTokenPair`.

#### refresh()
1. SHA-256(rawRefreshToken) → busca en `refresh_tokens`.
2. Verifica que no esté revocado ni expirado → 401.
3. Marca token viejo como `used` + `revoked(ROTATION)`.
4. Genera nuevo par de tokens.
5. Retorna nuevo `AuthTokenPair`.

#### forgotPassword() / resetPassword()
- **forgotPassword():** Siempre 202 (no revela si el email existe). Si existe: genera token opaco, SHA-256, TTL 1 hora, envía enlace por email.
- **resetPassword():** SHA-256(token) → busca → valida expiración → actualiza `password_hash` → marca token como usado → revoca **todos** los refresh tokens del usuario (logout global automático).

### 4.4 UserService — changePassword()

Después de verificar la contraseña actual y actualizar el hash, llama a `refreshTokenRepository.revokeAllByUserId(userId, "LOGOUT_ALL")`. Cualquier sesión abierta queda inválida en el siguiente refresh.

---

## 5. Contexto Auth — Infrastructure

### 5.1 Controllers

#### AuthController (`/api/v1/auth`)
| Método | Path | Auth requerida | Status | Descripción |
|--------|------|:--------------:|--------|-------------|
| POST | `/register` | No | 201 | Registro con email, username, password |
| POST | `/verify-email` | No | 204 | Verificación de email con código 6 dígitos |
| POST | `/complete-profile` | JWT | 204 | Completa perfil personal → ACTIVE |
| POST | `/login` | No | 200 | Login email+password → tokens |
| POST | `/refresh` | No | 200 | Rotación de refresh token |
| POST | `/logout` | JWT | 204 | Revoca refresh token actual |
| POST | `/logout-all` | JWT | 204 | Revoca todos los refresh tokens |
| POST | `/forgot-password` | No | 202 | Solicita reset de contraseña |
| POST | `/reset-password` | No | 204 | Ejecuta reset con token |

#### UserController (`/api/v1/users`)
| Método | Path | Auth requerida | Status | Descripción |
|--------|------|:--------------:|--------|-------------|
| GET | `/me` | JWT | 200 | Perfil del usuario autenticado |
| PATCH | `/me` | JWT | 200 | Actualiza name / avatarUrl |
| POST | `/me/change-password` | JWT | 204 | Cambia contraseña + revoca tokens |
| GET | `/me/linked-accounts` | JWT | 200 | Lista cuentas OAuth vinculadas |
| DELETE | `/me/linked-accounts/{provider}` | JWT | 204 | Desvincula proveedor OAuth |
| POST | `/{userId}/roles/{role}` | `ROLE_MANAGE` o `ROLE_ASSIGN` (sin ADMIN/SUPERADMIN roles) | 204 | Asigna rol |
| DELETE | `/{userId}/roles/{role}` | `ROLE_MANAGE` o `ROLE_ASSIGN` (sin ADMIN/SUPERADMIN roles) | 204 | Revoca rol |
| POST | `/{userId}/suspend` | `USER_WRITE` | 204 | Suspende cuenta |
| POST | `/{userId}/activate` | `USER_WRITE` | 204 | Reactiva cuenta |

#### LoginHistoryController
| Método | Path | Auth requerida | Descripción |
|--------|------|:--------------:|-------------|
| GET | `/api/v1/users/me/login-history` | JWT | Historial propio (`?from=&to=` ISO 8601) |
| GET | `/api/v1/users/me/login-history/last` | JWT | Último login propio |
| GET | `/api/v1/admin/login-sessions` | `AUDIT_READ` | Todas las sesiones (`?from=&to=&userId=`) |
| GET | `/api/v1/admin/api-errors` | `AUDIT_READ` | Errores del API (`?from=&to=&statusCode=`) |

#### PersonController (`/api/v1/persons`)
| Método | Path | Permiso requerido | Status | Descripción |
|--------|------|:-----------------:|--------|-------------|
| POST | `/` | `PERSON_MANAGE` | 201 | Crea persona |
| GET | `/{id}` | `PERSON_MANAGE` | 200 | Obtiene persona por ID |
| GET | `/by-document` | `PERSON_MANAGE` | 200 | Busca por tipo + número de documento |
| PATCH | `/{id}` | `PERSON_MANAGE` | 200 | Actualiza datos personales |
| PUT | `/{id}/user/{userId}` | `PERSON_MANAGE` | 200 | Vincula persona a usuario |

Tienen `PERSON_MANAGE`: `ROLE_MANAGER` y `ROLE_SUPERADMIN`. `ROLE_ADMIN` **no** tiene este permiso (ver sección 8.3).

### 5.2 GlobalExceptionHandler

`@RestControllerAdvice` con `ApiErrorRepositoryPort` inyectado vía `@RequiredArgsConstructor`.

**Lógica de persistencia:**
- **400** (validation): no persiste — ruido de validación normal.
- **401** (unauthorized): no persiste — intentos de auth esperados.
- **Resto de 4xx / 5xx**: persiste en `api_error_log`.

El método `persistError()` interno usa `try-catch` — si la BD falla solo loggea `WARN`, evitando un error-en-error-handler en cascade.

Extrae el `userId` del `SecurityContextHolder` si hay sesión activa (para correlacionar el error con el usuario).

**Formato de respuesta estándar:**
```json
{ "error": "error_code", "message": "Descripción legible", "timestamp": "2025-..." }
```

### 5.3 Persistencia — Decisiones Técnicas

#### BaseEntity — campos de auditoría
Todos los campos excepto `id`: `created_at`, `created_by`, `updated_at`, `updated_by`, `deleted_at`, `deleted_by`, `version`. Sin `company_id` — no es un sistema multi-tenant.

#### UserRoleJpaEntity — clave compuesta
La tabla `user_roles` tiene `PRIMARY KEY (user_id, role_id)` sin columna `id` propia. Usa `@EmbeddedId UserRoleId`. La revocación de rol usa native query para compatibilidad con H2 en tests.

#### AuditLogJpaEntity — TEXT en lugar de JSONB
`old_values` y `new_values` usan `columnDefinition = "text"` en la entidad JPA para que H2 no falle. En producción, V1 crea las columnas como `JSONB` real.

#### Tokens — nunca en texto plano
Todos los tokens sensibles se hashean con SHA-256 antes de persistir:
- Refresh tokens → `tokenPort.hashToken(rawRefreshToken)`
- Password reset tokens → `tokenPort.hashToken(rawResetToken)`
- Códigos de verificación de email → `tokenPort.hashToken(verificationCode)`

#### Tablas append-only
`LoginSessionJpaEntity` y `ApiErrorJpaEntity` **no extienden** `BaseEntity` — son solo-inserción sin soft-delete ni campos de auditoría modificables.

### 5.4 JwtAdapter

Implementa `TokenPort`. Usa JJWT 0.12.6.

| Método | Descripción |
|--------|-------------|
| `generateAccessToken(user, permissions)` | JWT HS256, `sub=userId`, `exp=15min`, claims: `email`, `roles[]`, `status`, `perms[]` |
| `extractPayload(token)` | Parsea JWT → `JwtPayload{userId, roles, permissions, status}` — un solo parse |
| `extractUserId(token)` | Delega a `extractPayload` → extrae `userId` |
| `isAccessTokenValid(token)` | Delega a `extractPayload` → `isPresent()` |
| `generateRefreshToken()` | `UUID.randomUUID() + UUID.randomUUID()` — token opaco largo |
| `generateVerificationCode()` | 6 dígitos via `SecureRandom` (`%06d`) |
| `hashToken(raw)` | SHA-256 → Base64 |

**JWT claims completos:**
```json
{
  "sub": "42",
  "email": "user@example.com",
  "roles": ["ROLE_USER"],
  "status": "ACTIVE",
  "perms": ["USER_READ"],
  "iat": 1234567890,
  "exp": 1234568790
}
```

### 5.5 JwtAuthenticationFilter

`OncePerRequestFilter` que corre antes de Spring Security. **No hace ninguna llamada a BD** — lee todo desde el JWT:

1. Extrae `Authorization: Bearer <token>`.
2. Llama `tokenPort.extractPayload(token)` → verifica firma/expiración y parsea de una vez.
3. Construye authorities desde el `JwtPayload`:
   - `roles` → `SimpleGrantedAuthority("ROLE_X")`
   - `permissions` → `SimpleGrantedAuthority("PERSON_MANAGE")`, etc.
   - `status` → `SimpleGrantedAuthority("STATUS_PENDING_PROFILE")`, etc.
4. Setea `UsernamePasswordAuthenticationToken(userId, null, authorities)` en `SecurityContextHolder`.
   - **Principal es `Long userId`**, no username ni email.
5. Token inválido / ausente → no setea nada → Spring Security devuelve 401.

`JwtPayload` es un record en `application.port.output`: `{userId, roles, permissions, status}`.

**Ventaja**: sin hit a BD en cada request autenticado — toda la información necesaria viaja en el JWT.

### 5.6 PendingProfileFilter

`OncePerRequestFilter` que corre **después** de `JwtAuthenticationFilter`:
1. Lee `Authentication` del `SecurityContextHolder`.
2. Si el usuario está autenticado y tiene la authority `STATUS_PENDING_PROFILE`:
   - Verifica que el path sea uno de los permitidos: `/api/v1/auth/complete-profile`, `/api/v1/auth/logout`, `/api/v1/auth/logout-all`, `/api/v1/users/me`.
   - Para cualquier otro path → devuelve 403 con `{"error":"profile_incomplete"}`.
3. No requiere llamada adicional a BD (el status ya está en las authorities, leído en el filtro anterior).

### 5.7 OAuthSuccessHandler

Se activa al completar el OAuth2 code exchange:
1. Extrae `sub`, email y name del `OAuth2User` según el proveedor:
   - **Google / Microsoft**: `sub` nativo, email del claim `email`.
   - **GitHub**: `sub = String.valueOf(id)`, email del claim `email` (puede ser null si es privado).
2. Llama `authUseCase.loginWithOAuth(...)`.
3. Redirige a `{frontendUrl}/oauth/callback?access_token=...&refresh_token=...`.

### 5.8 OAuthUserService

Extiende `DefaultOAuth2UserService`. Solo enriquece el `OAuth2User` de **GitHub** para obtener el email privado cuando el perfil lo oculta (llama a `/user/emails` en la API de GitHub). Google y Microsoft ya incluyen el email en el token de identidad.

---

## 6. Contexto Person

### 6.1 Person (record — 13 campos)

```
id | userId | documentType | documentNumber
firstName | paternalSurname | maternalSurname
dateOfBirth | gender | phone | countryCode | ubigeo | createdAt
```

| Campo | Obligatorio | Descripción |
|-------|:-----------:|-------------|
| `id` | — | Generado por BD |
| `userId` | No | FK a `users.id` — nullable (persona sin cuenta) |
| `documentType` | No | `DNI \| PASSPORT \| CE \| RUC` — debe ir junto a `documentNumber` |
| `documentNumber` | No | Debe ir junto a `documentType` |
| `firstName` | **Sí** | Único campo obligatorio — soporta perfiles OAuth parciales |
| `paternalSurname` | No | Nullable para perfiles OAuth |
| `maternalSurname` | No | Nullable para perfiles OAuth |
| `dateOfBirth` | No | Nullable para perfiles OAuth |
| `gender` | No | `MALE \| FEMALE \| OTHER` |
| `phone` | No | — |
| `countryCode` | No | ISO 3166-1 alpha-2, e.g. `"PE"` |
| `ubigeo` | No | UBIGEO peruano de 6 dígitos (solo cuando `countryCode = "PE"`) |

**Invariante:** `documentType` y `documentNumber` deben ser ambos null o ambos no-null.

**Métodos de dominio:**
- `withUserId(Long)` → nueva Person con userId actualizado.
- `fullName()` → `"paternalSurname maternalSurname, firstName"` (formato RENIEC) o solo `firstName` si no hay apellidos.

### 6.2 PersonService — Operaciones

| Operación | Lógica |
|-----------|--------|
| `create(cmd)` | Valida unicidad de `(documentType, documentNumber)` → 409 si existe → persiste |
| `getById(id)` | 404 si no existe |
| `getByDocument(type, number)` | 404 si no existe |
| `update(id, cmd)` | Carga existente → actualiza campos del command → persiste |
| `linkUser(personId, userId)` | Carga Person → `person.withUserId(userId)` → persiste |

---

## 7. Flujos de Negocio Detallados

### 7.1 Registro completo — 3 pasos

```
Cliente                          ms-auth
  │                                 │
  ├─POST /auth/register────────────▶│  1. Valida email único
  │  {email, username, password}    │  2. Valida username único
  │                                 │  3. BCrypt(password, cost=12)
  │◀─201 {user, PENDING_VERIF}─────│  4. User(status=PENDING_VERIFICATION)
  │                                 │  5. Código 6 dígitos → SHA-256 → BD (TTL 5 min)
  │                                 │  6. Email con código
  │                                 │
  ├─POST /auth/verify-email────────▶│  1. Busca EmailVerification activo
  │  {email, code: "123456"}        │  2. SHA-256(code) == token_hash?
  │                                 │  3. ¿No expirado?
  │◀─204 No Content─────────────── │  4. User → PENDING_PROFILE, emailVerified=true
  │                                 │
  ├─POST /auth/login───────────────▶│  1. canLogin() → PENDING_PROFILE ✓
  │  {email, password}              │  2. BCrypt.matches(password, hash)
  │◀─200 {accessToken, refresh}────│  3. JWT(15min) + refresh(UUID×2)
  │                                 │  4. LoginSession persisted
  │                                 │
  ├─POST /auth/complete-profile────▶│  1. Verifica status == PENDING_PROFILE
  │  {firstName, paternalSurname,   │  2. Verifica no hay Person para userId
  │   maternalSurname, dateOfBirth, │  3. Crea Person con todos los datos
  │   countryCode, ubigeo*, phone*} │  4. User(name=firstName, status=ACTIVE)
  │◀─204 No Content─────────────── │
```

`(*)` = campo opcional

### 7.2 Login Email / Password

```
POST /auth/login {email, password}
  → 401 genérico si email no existe        (no revela existencia)
  → 403 si !canLogin():
      SUSPENDED       → "account_suspended"
      PENDING_VERIF.  → "account_not_active"
      DELETED         → "account_not_active"
  → 401 si BCrypt no coincide
  → JWT(15min) + refresh(UUID×2) → SHA-256 → refresh_tokens
  → LoginSession guardada
  → 200 {accessToken, refreshToken, tokenType:"Bearer", expiresIn:900}
```

### 7.3 Refresh Token (rotación)

```
POST /auth/refresh {refreshToken}
  → SHA-256(refreshToken) → busca en refresh_tokens
  → 401 si no existe / revocado / expirado
  → revoca token viejo con reason=ROTATION
  → genera nuevo access token + refresh token
  → persiste nuevo refresh_token
  → 200 {nuevos tokens}
```

### 7.4 OAuth2 (Google / GitHub / Microsoft)

```
1. Cliente abre: GET /oauth2/authorization/{google|github|microsoft}
   Spring Security redirige al proveedor

2. Proveedor redirige a: /login/oauth2/code/{provider}
   OAuthUserService: enriquece OAuth2User (email privado GitHub si aplica)

3. OAuthSuccessHandler:
   → extrae sub, email, name
   → loginWithOAuth(provider, sub, email, name, ip, device)
       ├─ OAuthAccount ya existe → carga User
       └─ No existe:
           ├─ Busca User por email
           │   ├─ Encontrado → reutiliza
           │   └─ No existe → crea User(ACTIVE) + Person parcial
           └─ Crea OAuthAccount + sendOAuthAccountLinked() al email del usuario
   → emite tokens
   → redirect: {frontendUrl}/oauth/callback?access_token=...&refresh_token=...
```

### 7.5 Forgot / Reset Password

```
POST /auth/forgot-password {email}
  → siempre 202 (no revela si el email existe — OWASP)
  → si existe: token opaco → SHA-256 → TTL 1h → enlace por email

POST /auth/reset-password {token, newPassword}
  → SHA-256(token) → busca en password_reset_tokens
  → 401 si expirado o no existe
  → BCrypt(newPassword) → actualiza password_hash
  → marca token como usado
  → revoca TODOS los refresh_tokens del usuario (logout global)
  → si email no estaba verificado: withEmailVerified() → PENDING_PROFILE
```

### 7.6 Change Password (autenticado)

```
POST /api/v1/users/me/change-password {currentPassword, newPassword}
  → findPasswordHashById(userId) → 400 si no tiene contraseña (usuario solo OAuth)
  → BCrypt.matches(currentPassword, hash) → 401 si no coincide
  → BCrypt(newPassword) → actualiza password_hash
  → revokeAllByUserId(userId, "LOGOUT_ALL")   ← sesiones anteriores invalidadas
  → 204 No Content
```

---

## 8. Seguridad

### 8.1 Cadena de filtros

```
Request
  │
  ▼
JwtAuthenticationFilter      ← parsea JWT, setea authorities (roles + perms + STATUS_*) — sin DB call
  │
  ▼
PendingProfileFilter          ← si STATUS_PENDING_PROFILE, solo permite 4 endpoints
  │
  ▼
Spring Security FilterChain  ← anyRequest().authenticated()
  │
  ▼
Controller                   ← @PreAuthorize("hasAuthority('PERMISO')") — autorización granular
```

### 8.2 Reglas de acceso (SecurityConfig)

```
Público (permitAll):
  POST  /api/v1/auth/register
  POST  /api/v1/auth/login
  POST  /api/v1/auth/refresh
  POST  /api/v1/auth/forgot-password
  POST  /api/v1/auth/reset-password
  POST  /api/v1/auth/verify-email
  GET   /api/v1/auth/oauth2/failure
        /oauth2/**
        /login/oauth2/**
        /actuator/health

Todo lo demás → anyRequest().authenticated()
```

**Las restricciones de acceso se aplican en los controllers con `@PreAuthorize("hasAuthority('PERMISO')")`** — no en matchers de `SecurityConfig`. Los permisos viajan en el JWT claim `perms[]` y son leídos por el filtro sin llamada a BD. Ver sección 8.3.

Autenticado — pero PENDING_PROFILE restringido por PendingProfileFilter:
- `/api/v1/auth/complete-profile` — único endpoint productivo para PENDING_PROFILE
- `/api/v1/auth/logout`
- `/api/v1/auth/logout-all`
- `/api/v1/users/me` — puede ver su status

### 8.3 Sistema de Roles y Permisos Granular

La autorización es **100% basada en permisos** (`hasAuthority()`). Los roles definen QUÉ permisos tiene un usuario (asignados vía `role_permissions` en BD). Spring Security evalúa permisos individuales — no roles — en cada endpoint.

#### Roles definidos

| Rol | Quién | Puede asignar |
|-----|-------|---------------|
| `ROLE_SUPERADMIN` | Propietario / desarrollador del sistema | Cualquier rol (tiene `ROLE_MANAGE`) |
| `ROLE_ADMIN` | Administradores del sistema | Solo `ROLE_USER` y `ROLE_MANAGER` (tiene `ROLE_ASSIGN`) |
| `ROLE_MANAGER` | Usuarios con poder para gestionar personas | — |
| `ROLE_USER` | Usuarios normales | — |

#### Flujo: cómo llegan los permisos al request

```
Login / Refresh
  │
  ├─ userRepository.findPermissionsByUserId(userId)
  │   └─ JOIN user_roles → role_permissions → permissions
  │
  ├─ tokenPort.generateAccessToken(user, permissions)
  │   └─ JWT claims: roles[], status, perms[]
  │
Request autenticado
  │
  └─ JwtAuthenticationFilter.extractPayload(token)
      └─ authorities = roles + permissions + STATUS_*
         └─ sin DB call — todo en el JWT
```

#### Restricción especial: assignRole / revokeRole

ADMIN tiene `ROLE_ASSIGN` (asigna USER y MANAGER). SUPERADMIN tiene `ROLE_MANAGE` (asigna cualquier rol):

```java
@PreAuthorize("hasAuthority('ROLE_MANAGE') or (hasAuthority('ROLE_ASSIGN') and !#role.equals('ROLE_ADMIN') and !#role.equals('ROLE_SUPERADMIN'))")
```

#### Permisos por rol

| Permiso | USER | MANAGER | ADMIN | SUPERADMIN |
|---------|:----:|:-------:|:-----:|:----------:|
| `USER_READ` | ✓ | ✓ | ✓ | ✓ |
| `PERSON_MANAGE` | — | ✓ | — | ✓ |
| `USER_WRITE` | — | — | ✓ | ✓ |
| `USER_DELETE` | — | — | ✓ | ✓ |
| `ROLE_ASSIGN` | — | — | ✓ | ✓ |
| `AUDIT_READ` | — | — | ✓ | ✓ |
| `OAUTH_MANAGE` | — | — | ✓ | ✓ |
| `ROLE_MANAGE` | — | — | — | ✓ |
| `SYSTEM_CONFIG` | — | — | — | ✓ |

> **Decisión de diseño:** ADMIN no tiene `PERSON_MANAGE`. ADMIN gestiona identidades (cuentas, roles, suspensiones). MANAGER gestiona datos personales (personas). Responsabilidades separadas.
>
> Si en el futuro un admin necesita ver personas, se agrega `PERSON_MANAGE` a `ROLE_ADMIN` en una migración — sin tocar código.

### 8.4 Headers de Seguridad HTTP

| Header | Valor |
|--------|-------|
| `Strict-Transport-Security` | `max-age=31536000; includeSubDomains; preload` |
| `Content-Security-Policy` | `default-src 'self'; frame-ancestors 'none'` |
| `X-Frame-Options` | `DENY` |
| `X-Content-Type-Options` | `nosniff` |
| `Referrer-Policy` | `strict-origin-when-cross-origin` |

### 8.5 Gestión de sesiones

- `SessionCreationPolicy.STATELESS` — sin sesiones HTTP.
- CSRF deshabilitado (API REST stateless con JWT, sin cookies de sesión).
- BCrypt costo 12 (~300ms por hash — balance seguridad/rendimiento).

---

## 9. Logging Layer

### 9.1 login_sessions

Tabla append-only. Se inserta en `AuthService` al final de `login()` y `loginWithOAuth()`, después de emitir tokens.

```sql
login_sessions (id, user_id, email, ip_address, device_info, occurred_at)
-- Índices: (user_id, occurred_at DESC), occurred_at DESC
```

**Consultas disponibles:**
- `GET /api/v1/users/me/login-history?from=...&to=...` → historial propio por rango
- `GET /api/v1/users/me/login-history/last` → último login
- `GET /api/v1/admin/login-sessions?from=...&to=...&userId=` → admin (userId opcional)

### 9.2 api_error_log

Tabla append-only. Se inserta en `GlobalExceptionHandler` para status ≥ 400, excepto 400 y 401.

```sql
api_error_log (id, user_id, path, method, status_code, error_code, message, ip_address, occurred_at)
-- Índices: occurred_at, status_code, user_id
```

**Lógica de filtrado:**
| Status | ¿Persiste? | Motivo |
|--------|:----------:|--------|
| 400 | No | Ruido de validación — volumen alto, no accionable |
| 401 | No | Intentos de auth normales |
| 403, 404, 409, 500+ | Sí | Errores que requieren atención |

**Consulta disponible:**
- `GET /api/v1/admin/api-errors?from=...&to=...&statusCode=` → admin (statusCode opcional)

---

## 10. Tests

### 10.1 Estrategia por capa

| Tipo | Tecnología | Alcance |
|------|-----------|---------|
| Unit — Service | JUnit 5 + Mockito | Lógica de negocio, todos los ports mockeados |
| Unit — Controller | `@WebMvcTest` + MockMvc | Validaciones Bean Validation, serialización HTTP, status codes |
| Integration — Adapter | `@DataJpaTest` + H2 | Queries JPA, constraints, soft-delete, índices |
| Architecture | ArchUnit 1.3.0 | Dependencias entre capas hexagonales |

### 10.2 Configuración H2 para tests

```yaml
spring:
  datasource:
    url: jdbc:h2:mem:testdb;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;INIT=CREATE SCHEMA IF NOT EXISTS auth_schema
  jpa:
    hibernate.ddl-auto: create-drop
  flyway:
    enabled: false
```

`MODE=PostgreSQL` habilita sintaxis PostgreSQL en H2. Flyway deshabilitado — DDL generado por Hibernate.

### 10.3 Regla @WebMvcTest

Todo test `@WebMvcTest` necesita:
```java
@MockBean com.example.auth.application.port.output.ApiErrorRepositoryPort apiErrorRepository;
```
Porque `GlobalExceptionHandler` tiene `@RequiredArgsConstructor` con ese port y Spring lo registra automáticamente en el contexto Web.

### 10.4 JaCoCo — cobertura 100%

Exclusiones configuradas:
```
config/**              ← SecurityConfig, filtros, handlers OAuth
**/*Application.class
dto/**                 ← records de request/response
```

### 10.5 ArchUnit

`ArchRulesTest` valida sobre el paquete raíz `com.example`:
- **Domain** no importa Spring, JPA ni nada de Infrastructure.
- **Application** no importa nada de Infrastructure.
- **Controllers** solo llaman a Use Cases — nunca a Repository directamente.
- **Adapters** implementan ports (no al revés).

---

## 11. Mejoras Pendientes

### 11.1 Rate Limiting — NO implementado

La tabla `login_attempts` existe en V1 pero **ningún servicio la usa**. No hay protección contra fuerza bruta en `/login`.

**Opciones:**
- Usar `login_attempts`: si hay N fallos en M minutos para un email o IP → 429 `TooManyRequestsException`.
- bucket4j + Redis para rate limiting distribuido a nivel de filtro (más escalable).

### 11.2 MFA — Declarado, no implementado

`mfaEnabled` y `mfa_secret_hash` existen en el schema pero los endpoints para activar/verificar TOTP no están implementados. El campo siempre vale `false`.

**Pendiente:**
- `POST /me/mfa/setup` → genera secreto TOTP, devuelve QR.
- `POST /me/mfa/confirm` → valida primer código para activar.
- `POST /me/mfa/disable` → desactiva con confirmación de contraseña.
- En `login()`: si `mfaEnabled=true`, no emitir tokens hasta validar el código TOTP adicional.

### 11.3 Email enumeration en registro

`register()` devuelve 409 si el email ya existe. Esto permite a un atacante usar `/register` como oráculo para descubrir qué emails están registrados.

**Mejora:** Devolver siempre 201 (o 202) y reenviar el email de verificación si el email ya existe — el atacante no puede distinguir entre un email nuevo y uno existente.

### 11.4 Ausencia de Testcontainers

Los tests de integración usan H2 en modo PostgreSQL. No es 100% equivalente: JSONB operators, `RETURNING`, CTEs complejos y algunas diferencias de tipos pueden no detectarse.

**Mejora:** Perfil `integration` en CI con Testcontainers + PostgreSQL real para los `*IT.java`.

### 11.5 Tokens JWT sin blacklist

El access token (15 min) sigue siendo válido hasta su expiración natural después de un logout. El refresh token se revoca, pero el access token ya emitido no puede revocarse sin blacklist.

**Opciones:**
- Reducir TTL del access token a 5 minutos.
- Blacklist de JTI (JWT ID) en Redis con TTL igual al del token.
- Tokens de referencia (opaque) en lugar de JWT — más costosos pero revocables al instante.
