-- Fix: Hibernate expects VARCHAR, Flyway V005 created CHAR(6) (bpchar).
-- Functionally equivalent; avoids schema-validation failure on startup.
ALTER TABLE clinical.children
    ALTER COLUMN ubigeo_codigo TYPE VARCHAR(6);
