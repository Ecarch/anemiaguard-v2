-- =============================================================================
-- V1 - Login System Schema
-- Entidades: users, oauth_accounts, roles, permissions, refresh_tokens,
--            login_attempts, password_reset_tokens, email_verifications, audit_log
-- Todos los campos de auditoría BaseEntity están presentes en tablas con estado.
-- Las tablas de solo inserción (audit_log, login_attempts) no los necesitan.
-- =============================================================================

CREATE SCHEMA IF NOT EXISTS auth_schema;

-- =============================================================================
-- USERS
-- =============================================================================
CREATE TABLE auth_schema.users (
    id               BIGSERIAL     PRIMARY KEY,
    email            VARCHAR(255)  UNIQUE,                -- null si OAuth sin email público
    name             VARCHAR(255),
    avatar_url       VARCHAR(500),
    status           VARCHAR(30)   NOT NULL DEFAULT 'PENDING_VERIFICATION',
    -- Posibles valores: PENDING_VERIFICATION, PENDING_PROFILE, ACTIVE, SUSPENDED, DELETED
    email_verified   BOOLEAN       NOT NULL DEFAULT FALSE,
    password_hash    VARCHAR(255),                        -- null si el usuario solo usa OAuth
    mfa_enabled      BOOLEAN       NOT NULL DEFAULT FALSE,
    mfa_secret_hash  VARCHAR(500),                        -- secreto TOTP cifrado en AES-256
    -- BaseEntity audit fields
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by       BIGINT        NOT NULL DEFAULT 0,
    updated_at       TIMESTAMPTZ,
    updated_by       BIGINT,
    deleted_at       TIMESTAMPTZ,
    deleted_by       BIGINT,
    version          BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX idx_users_email     ON auth_schema.users(email)  WHERE deleted_at IS NULL;
CREATE INDEX idx_users_status    ON auth_schema.users(status) WHERE deleted_at IS NULL;

-- =============================================================================
-- OAUTH_ACCOUNTS — Proveedores vinculados por usuario
-- Un usuario puede tener Google + GitHub + Microsoft al mismo tiempo
-- =============================================================================
CREATE TABLE auth_schema.oauth_accounts (
    id             BIGSERIAL    PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES auth_schema.users(id),
    provider       VARCHAR(30)  NOT NULL,                 -- GOOGLE | MICROSOFT | GITHUB
    provider_sub   VARCHAR(255) NOT NULL,                 -- ID único del proveedor (estable)
    provider_email VARCHAR(255),                          -- email reportado por el proveedor
    provider_name  VARCHAR(255),                          -- nombre del perfil del proveedor
    -- BaseEntity audit fields
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by     BIGINT       NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ,
    updated_by     BIGINT,
    deleted_at     TIMESTAMPTZ,
    deleted_by     BIGINT,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uq_oauth_provider_sub UNIQUE (provider, provider_sub)
);

CREATE INDEX idx_oauth_user     ON auth_schema.oauth_accounts(user_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_oauth_provider ON auth_schema.oauth_accounts(provider, provider_sub) WHERE deleted_at IS NULL;

-- =============================================================================
-- ROLES
-- =============================================================================
CREATE TABLE auth_schema.roles (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL UNIQUE,
    description VARCHAR(255),
    -- BaseEntity audit fields
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT       NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    deleted_at  TIMESTAMPTZ,
    deleted_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0
);

-- =============================================================================
-- PERMISSIONS
-- =============================================================================
CREATE TABLE auth_schema.permissions (
    id          BIGSERIAL    PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,             -- USER_READ, USER_WRITE, ADMIN_ACCESS
    description VARCHAR(255),
    -- BaseEntity audit fields
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT       NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    deleted_at  TIMESTAMPTZ,
    deleted_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0
);

-- =============================================================================
-- ROLE_PERMISSIONS — Muchos a muchos: Rol ↔ Permiso
-- =============================================================================
CREATE TABLE auth_schema.role_permissions (
    role_id       BIGINT NOT NULL REFERENCES auth_schema.roles(id),
    permission_id BIGINT NOT NULL REFERENCES auth_schema.permissions(id),
    PRIMARY KEY (role_id, permission_id)
);

-- =============================================================================
-- USER_ROLES — Muchos a muchos: Usuario ↔ Rol
-- Incluye soporte para roles temporales (expires_at)
-- =============================================================================
CREATE TABLE auth_schema.user_roles (
    user_id    BIGINT      NOT NULL REFERENCES auth_schema.users(id),
    role_id    BIGINT      NOT NULL REFERENCES auth_schema.roles(id),
    granted_by BIGINT,                                    -- admin que asignó el rol
    granted_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    expires_at TIMESTAMPTZ,                               -- null = rol permanente
    PRIMARY KEY (user_id, role_id)
);

CREATE INDEX idx_user_roles_user ON auth_schema.user_roles(user_id);

-- =============================================================================
-- REFRESH_TOKENS
-- Solo se guarda el hash SHA-256 del token real (nunca el token en texto plano)
-- Al usarse se marca used_at y se genera uno nuevo (rotación)
-- Al cerrar sesión se marca revoked_at
-- =============================================================================
CREATE TABLE auth_schema.refresh_tokens (
    id             BIGSERIAL    PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES auth_schema.users(id),
    token_hash     VARCHAR(255) NOT NULL UNIQUE,           -- SHA-256 del refresh token
    device_info    VARCHAR(500),                          -- "Chrome 124 / Windows 11"
    ip_address     VARCHAR(45),                           -- IPv4 o IPv6
    expires_at     TIMESTAMPTZ  NOT NULL,
    used_at        TIMESTAMPTZ,                           -- null = no usado todavía
    revoked_at     TIMESTAMPTZ,                           -- null = vigente
    revoke_reason  VARCHAR(100),                          -- LOGOUT | ROTATION | ADMIN_REVOKE
    -- BaseEntity audit fields
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by     BIGINT       NOT NULL DEFAULT 0,
    updated_at     TIMESTAMPTZ,
    updated_by     BIGINT,
    deleted_at     TIMESTAMPTZ,
    deleted_by     BIGINT,
    version        BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_refresh_user    ON auth_schema.refresh_tokens(user_id) WHERE deleted_at IS NULL;
CREATE INDEX idx_refresh_expires ON auth_schema.refresh_tokens(expires_at) WHERE revoked_at IS NULL AND deleted_at IS NULL;

-- =============================================================================
-- LOGIN_ATTEMPTS — Rate limiting y detección de fuerza bruta
-- Tabla de solo inserción — sin campos de auditoría modificables
-- =============================================================================
CREATE TABLE auth_schema.login_attempts (
    id             BIGSERIAL    PRIMARY KEY,
    identifier     VARCHAR(255) NOT NULL,                 -- email o username intentado
    ip_address     VARCHAR(45)  NOT NULL,
    success        BOOLEAN      NOT NULL DEFAULT FALSE,
    failure_reason VARCHAR(100),                          -- WRONG_PASSWORD | USER_NOT_FOUND | ACCOUNT_LOCKED
    user_agent     VARCHAR(500),
    attempted_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_attempts_identifier ON auth_schema.login_attempts(identifier, attempted_at);
CREATE INDEX idx_attempts_ip         ON auth_schema.login_attempts(ip_address, attempted_at);

-- =============================================================================
-- PASSWORD_RESET_TOKENS
-- El token real nunca se guarda — solo su hash SHA-256
-- =============================================================================
CREATE TABLE auth_schema.password_reset_tokens (
    id          BIGSERIAL    PRIMARY KEY,
    user_id     BIGINT       NOT NULL REFERENCES auth_schema.users(id),
    token_hash  VARCHAR(255) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ  NOT NULL,
    used_at     TIMESTAMPTZ,
    -- BaseEntity audit fields
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by  BIGINT       NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ,
    updated_by  BIGINT,
    deleted_at  TIMESTAMPTZ,
    deleted_by  BIGINT,
    version     BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_pwd_reset_user    ON auth_schema.password_reset_tokens(user_id);
CREATE INDEX idx_pwd_reset_expires ON auth_schema.password_reset_tokens(expires_at) WHERE used_at IS NULL;

-- =============================================================================
-- EMAIL_VERIFICATIONS
-- Token enviado al email para confirmar la dirección
-- =============================================================================
CREATE TABLE auth_schema.email_verifications (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES auth_schema.users(id),
    email        VARCHAR(255) NOT NULL,                   -- email a verificar
    token_hash   VARCHAR(255) NOT NULL UNIQUE,
    expires_at   TIMESTAMPTZ  NOT NULL,
    verified_at  TIMESTAMPTZ,
    -- BaseEntity audit fields
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_by   BIGINT       NOT NULL DEFAULT 0,
    updated_at   TIMESTAMPTZ,
    updated_by   BIGINT,
    deleted_at   TIMESTAMPTZ,
    deleted_by   BIGINT,
    version      BIGINT       NOT NULL DEFAULT 0
);

CREATE INDEX idx_email_verif_user    ON auth_schema.email_verifications(user_id);
CREATE INDEX idx_email_verif_expires ON auth_schema.email_verifications(expires_at) WHERE verified_at IS NULL;

-- =============================================================================
-- AUDIT_LOG — Registro inmutable de todas las acciones del sistema
-- Nunca se modifica ni se borra — solo INSERT
-- =============================================================================
CREATE TABLE auth_schema.audit_log (
    id           BIGSERIAL    PRIMARY KEY,
    actor_id     BIGINT,                                  -- null si es acción del sistema
    actor_email  VARCHAR(255),
    action       VARCHAR(100) NOT NULL,                   -- USER_REGISTERED | LOGIN_SUCCESS | ROLE_ASSIGNED
    entity       VARCHAR(100) NOT NULL,                   -- User | OAuthAccount | Role
    entity_id    BIGINT,
    old_values   JSONB,                                   -- estado anterior (para updates)
    new_values   JSONB,                                   -- estado nuevo
    ip_address   VARCHAR(45),
    user_agent   VARCHAR(500),
    occurred_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_actor     ON auth_schema.audit_log(actor_id);
CREATE INDEX idx_audit_entity    ON auth_schema.audit_log(entity, entity_id);
CREATE INDEX idx_audit_occurred  ON auth_schema.audit_log(occurred_at);
CREATE INDEX idx_audit_action    ON auth_schema.audit_log(action);
