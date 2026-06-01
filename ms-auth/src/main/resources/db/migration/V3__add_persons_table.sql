-- Persons: natural persons independent of auth users
-- user_id is nullable — a person may or may not have a login account
-- All fields except first_name are nullable to support partial OAuth profiles
CREATE TABLE auth_schema.persons (
    id               BIGSERIAL       PRIMARY KEY,
    user_id          BIGINT          REFERENCES auth_schema.users(id) ON DELETE SET NULL,
    document_type    VARCHAR(20),
    document_number  VARCHAR(20),
    first_name       VARCHAR(100)    NOT NULL,
    paternal_surname VARCHAR(100),
    maternal_surname VARCHAR(100),
    date_of_birth    DATE,
    gender           VARCHAR(10),
    phone            VARCHAR(20),
    created_at       TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    created_by       BIGINT          NOT NULL,
    updated_at       TIMESTAMPTZ,
    updated_by       BIGINT,
    deleted_at       TIMESTAMPTZ,
    deleted_by       BIGINT,
    version          BIGINT          NOT NULL DEFAULT 0,

    CONSTRAINT uk_persons_document UNIQUE (document_type, document_number),
    CONSTRAINT uk_persons_user_id  UNIQUE (user_id)
);

CREATE INDEX idx_persons_document ON auth_schema.persons (document_type, document_number)
    WHERE document_type IS NOT NULL;
CREATE INDEX idx_persons_user_id  ON auth_schema.persons (user_id) WHERE user_id IS NOT NULL;
