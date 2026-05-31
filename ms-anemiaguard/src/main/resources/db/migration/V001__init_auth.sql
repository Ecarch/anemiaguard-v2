-- ─── AnemiaGuard v2 — Bootstrap: schemas, DB users, grants, auth tables ──────
-- Flyway runs as postgres admin (spring.flyway.user in application.yml).
-- Ref: AnemiaGuard_v2_Orquestacion.md §3.2 — database-per-service lógico.

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- ─── Schemas ─────────────────────────────────────────────────────────────────
CREATE SCHEMA IF NOT EXISTS auth;
CREATE SCHEMA IF NOT EXISTS clinical;
CREATE SCHEMA IF NOT EXISTS ia;

-- ─── DB users (idempotent) ────────────────────────────────────────────────────
-- java_app  = Java runtime user (auth + clinical owner; ia reader)
-- python_ia = Python IA worker  (ia owner; clinical reader)
DO $users$
BEGIN
  IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'java_app') THEN
    EXECUTE format('CREATE USER java_app WITH PASSWORD %L', '${JAVA_DB_PASSWORD}');
  END IF;
  IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'python_ia') THEN
    EXECUTE format('CREATE USER python_ia WITH PASSWORD %L', '${PYTHON_DB_PASSWORD}');
  END IF;
END $users$;

-- ─── Grants: java_app owns auth + clinical ───────────────────────────────────
GRANT USAGE, CREATE ON SCHEMA auth, clinical TO java_app;
GRANT ALL ON ALL TABLES    IN SCHEMA auth, clinical TO java_app;
GRANT ALL ON ALL SEQUENCES IN SCHEMA auth, clinical TO java_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA auth, clinical GRANT ALL ON TABLES    TO java_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA auth, clinical GRANT ALL ON SEQUENCES TO java_app;

-- java_app reads ia to display IA results to promotors
GRANT USAGE ON SCHEMA ia TO java_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA ia GRANT SELECT ON TABLES TO java_app;

-- ─── Grants: python_ia owns ia ───────────────────────────────────────────────
GRANT USAGE, CREATE ON SCHEMA ia TO python_ia;
GRANT ALL ON ALL TABLES    IN SCHEMA ia TO python_ia;
GRANT ALL ON ALL SEQUENCES IN SCHEMA ia TO python_ia;
ALTER DEFAULT PRIVILEGES IN SCHEMA ia GRANT ALL ON TABLES    TO python_ia;
ALTER DEFAULT PRIVILEGES IN SCHEMA ia GRANT ALL ON SEQUENCES TO python_ia;

-- python_ia reads clinical for joins with visits/children
GRANT USAGE ON SCHEMA clinical TO python_ia;
ALTER DEFAULT PRIVILEGES IN SCHEMA clinical GRANT SELECT ON TABLES TO python_ia;

-- ─── auth.users ──────────────────────────────────────────────────────────────
CREATE TABLE auth.users (
  id            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  email         VARCHAR(255) UNIQUE NOT NULL,
  password_hash VARCHAR(60) NOT NULL,
  full_name     VARCHAR(200),
  phone         VARCHAR(20),
  is_active     BOOLEAN NOT NULL DEFAULT true,
  created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at    TIMESTAMPTZ
);

CREATE TABLE auth.roles (
  id          SERIAL PRIMARY KEY,
  name        VARCHAR(50) UNIQUE NOT NULL,
  description TEXT
);

CREATE TABLE auth.user_roles (
  id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id     UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
  role_id     INT  NOT NULL REFERENCES auth.roles(id),
  assigned_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  assigned_by UUID REFERENCES auth.users(id),
  UNIQUE(user_id, role_id)
);

CREATE TABLE auth.audit_logs (
  id           UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  user_id      UUID REFERENCES auth.users(id),
  action       VARCHAR(100) NOT NULL,
  resource     VARCHAR(200),
  ip_address   VARCHAR(45),
  payload_hash VARCHAR(64),
  created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE auth.token_blacklist (
  id         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  token_jti  VARCHAR(36) UNIQUE NOT NULL,
  user_id    UUID REFERENCES auth.users(id),
  expires_at TIMESTAMPTZ,
  revoked_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_email         ON auth.users(email);
CREATE INDEX idx_user_roles_user     ON auth.user_roles(user_id);
CREATE INDEX idx_audit_logs_user     ON auth.audit_logs(user_id, created_at DESC);
CREATE INDEX idx_token_blacklist_jti ON auth.token_blacklist(token_jti);

-- Seed domain roles
INSERT INTO auth.roles(name, description) VALUES
  ('ADMIN',      'Administrador del sistema'),
  ('SUPERVISOR', 'Supervisor DESCO'),
  ('PROMOTOR',   'Promotor Comunitario'),
  ('MEDICO',     'Personal de Salud'),
  ('READONLY',   'Auditor / Consultor');

-- Trigger: audit_logs is append-only (business requirement)
CREATE OR REPLACE FUNCTION auth.prevent_audit_modification() RETURNS TRIGGER AS $$
BEGIN
  RAISE EXCEPTION 'audit_logs is append-only — modifications are not allowed';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_audit_immutable
  BEFORE UPDATE OR DELETE ON auth.audit_logs
  FOR EACH ROW EXECUTE FUNCTION auth.prevent_audit_modification();
