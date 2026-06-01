-- =============================================================================
-- V5 - Add username (alias/@handle) to users
-- Nullable for OAuth users who register without choosing a handle.
-- =============================================================================

ALTER TABLE auth_schema.users
    ADD COLUMN username VARCHAR(50) UNIQUE;

COMMENT ON COLUMN auth_schema.users.username IS
    'Unique @handle chosen at registration. NULL for OAuth-only accounts.';
