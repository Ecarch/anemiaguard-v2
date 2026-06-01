-- =============================================================================
-- V6 - Logging tables: login sessions + API error log
-- Both tables are append-only (INSERT only, no UPDATE/DELETE).
-- =============================================================================

-- =============================================================================
-- LOGIN_SESSIONS — One row per successful login (classic + OAuth)
-- Allows querying a user's login history by date range.
-- =============================================================================
CREATE TABLE auth_schema.login_sessions (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES auth_schema.users(id),
    email        VARCHAR(255),
    ip_address   VARCHAR(45),
    device_info  VARCHAR(500),
    occurred_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Composite index: user history queries (userId + date range)
CREATE INDEX idx_login_sessions_user_date
    ON auth_schema.login_sessions(user_id, occurred_at DESC);

-- Index for admin queries across all users by date range
CREATE INDEX idx_login_sessions_date
    ON auth_schema.login_sessions(occurred_at DESC);

-- =============================================================================
-- API_ERROR_LOG — Controller errors (4xx/5xx) with request context
-- 400 validation errors and 401 are excluded (too noisy / expected).
-- =============================================================================
CREATE TABLE auth_schema.api_error_log (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT,                                    -- null for anonymous requests
    path         VARCHAR(500) NOT NULL,
    method       VARCHAR(10)  NOT NULL,
    status_code  INTEGER      NOT NULL,
    error_code   VARCHAR(100),
    message      TEXT,
    ip_address   VARCHAR(45),
    occurred_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX idx_api_error_occurred ON auth_schema.api_error_log(occurred_at DESC);
CREATE INDEX idx_api_error_status   ON auth_schema.api_error_log(status_code, occurred_at DESC);
CREATE INDEX idx_api_error_user     ON auth_schema.api_error_log(user_id, occurred_at DESC)
    WHERE user_id IS NOT NULL;
