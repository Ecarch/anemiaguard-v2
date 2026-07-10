-- Fix remaining bpchar (CHAR) columns: Hibernate schema-validate expects VARCHAR.
-- V007 already fixed children.ubigeo_codigo; this fixes the PK and sex column.

-- 1) Drop FK from children.ubigeo_codigo → ubigeos.codigo (find by catalog to be safe).
DO $$
DECLARE v_con text;
BEGIN
    SELECT tc.constraint_name INTO v_con
    FROM information_schema.table_constraints tc
    JOIN information_schema.key_column_usage kcu
      ON tc.constraint_name = kcu.constraint_name
     AND tc.table_schema    = kcu.table_schema
    WHERE tc.constraint_type = 'FOREIGN KEY'
      AND tc.table_schema    = 'clinical'
      AND tc.table_name      = 'children'
      AND kcu.column_name    = 'ubigeo_codigo'
    LIMIT 1;
    IF v_con IS NOT NULL THEN
        EXECUTE 'ALTER TABLE clinical.children DROP CONSTRAINT ' || quote_ident(v_con);
    END IF;
END;
$$;

-- 2) Change PK type: CHAR(6) → VARCHAR(6).
ALTER TABLE clinical.ubigeos
    ALTER COLUMN codigo TYPE VARCHAR(6);

-- 3) Change sex: CHAR(1) → VARCHAR(1) (stored values 'M'/'F' are unaffected).
ALTER TABLE clinical.children
    ALTER COLUMN sex TYPE VARCHAR(1);

-- 4) Restore FK.
ALTER TABLE clinical.children
    ADD CONSTRAINT children_ubigeo_codigo_fkey
    FOREIGN KEY (ubigeo_codigo) REFERENCES clinical.ubigeos(codigo);
