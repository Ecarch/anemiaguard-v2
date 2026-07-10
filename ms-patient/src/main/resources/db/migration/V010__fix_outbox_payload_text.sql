-- Hibernate mapea payload como String (VARCHAR). PostgreSQL rechaza la escritura
-- en columnas JSONB cuando el driver envía el valor como character varying.
-- Cambiamos a TEXT: sigue almacenando JSON válido pero acepta VARCHAR directamente.
ALTER TABLE clinical.outbox_events
    ALTER COLUMN payload TYPE TEXT USING payload::text;
