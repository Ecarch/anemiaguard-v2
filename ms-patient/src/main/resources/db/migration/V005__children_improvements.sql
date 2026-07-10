-- V005__children_improvements.sql
-- Mejoras datos clínicos: ubigeo INEI, DNI apoderado, hemoglobina con corrección altitudinal MINSA.
-- Seed completo en V006__ubigeo_seed.sql

-- ═══════════════════════════════════════════════════════════════════════════════
-- 1. TABLA DE REFERENCIA UBIGEO  (INEI — Perú 2024)
--    Solo nivel distrito (código DDPPDD).
--    Dropdown en cascada: departamento → provincia → distrito via LEFT(codigo,N).
-- ═══════════════════════════════════════════════════════════════════════════════

CREATE TABLE clinical.ubigeos (
    codigo       CHAR(6)      PRIMARY KEY,   -- código INEI: 2=dep 2=prov 2=dist
    departamento VARCHAR(100) NOT NULL,
    provincia    VARCHAR(100) NOT NULL,
    distrito     VARCHAR(100) NOT NULL,
    activo       BOOLEAN      NOT NULL DEFAULT true
);

-- Índices para queries de cascada sin full-scan
CREATE INDEX idx_ubigeo_dep  ON clinical.ubigeos (LEFT(codigo, 2));
CREATE INDEX idx_ubigeo_prov ON clinical.ubigeos (LEFT(codigo, 4));

-- ═══════════════════════════════════════════════════════════════════════════════
-- 2. MEJORAS EN clinical.children
-- ═══════════════════════════════════════════════════════════════════════════════

ALTER TABLE clinical.children
    ADD COLUMN ubigeo_codigo CHAR(6)      REFERENCES clinical.ubigeos(codigo),
    ADD COLUMN comunidad     VARCHAR(150),          -- sector / caserío / AA.HH. sub-distrito
    ADD COLUMN address       TEXT,
    ADD COLUMN dni_nino      VARCHAR(8),
    ADD COLUMN updated_at    TIMESTAMPTZ  DEFAULT NOW();

-- Preservar zone como comunidad antes de eliminar columnas antiguas
UPDATE clinical.children SET comunidad = zone WHERE zone IS NOT NULL AND zone <> '';

ALTER TABLE clinical.children
    DROP COLUMN district,
    DROP COLUMN zone;

CREATE INDEX idx_children_ubigeo ON clinical.children (ubigeo_codigo)
    WHERE ubigeo_codigo IS NOT NULL;

-- ═══════════════════════════════════════════════════════════════════════════════
-- 3. MEJORAS EN clinical.guardians
-- ═══════════════════════════════════════════════════════════════════════════════

ALTER TABLE clinical.guardians
    ADD COLUMN dni        VARCHAR(8),             -- DNI del apoderado (obligatorio para MINSA)
    ADD COLUMN email      VARCHAR(150),
    ADD COLUMN is_primary BOOLEAN      NOT NULL DEFAULT false,
    ADD COLUMN created_at TIMESTAMPTZ  DEFAULT NOW(),
    ADD COLUMN updated_at TIMESTAMPTZ  DEFAULT NOW();

-- ═══════════════════════════════════════════════════════════════════════════════
-- 4. MEJORAS EN clinical.visits — hemoglobina + corrección altitudinal
--
--    corrected_hb_gdl: hemoglobina corregida por altitud (columna generada).
--    Factores: RM 250-2017-MINSA / tabla INACG-OPS.
--    Diagnóstico anemia niños 6–59 meses: corrected_hb < 11.0 g/dL.
--    Altitud (masl) → factor de corrección (sustracción)
--      < 1 000 m  → 0.0 g/dL
--      1 000–1 999 → 0.5
--      2 000–2 999 → 1.1
--      3 000–3 999 → 1.9
--      4 000–4 499 → 2.7
--      ≥ 4 500     → 3.5
-- ═══════════════════════════════════════════════════════════════════════════════

ALTER TABLE clinical.visits
    ADD COLUMN hemoglobin_gdl   DECIMAL(4,1)
        CHECK (hemoglobin_gdl   > 0 AND hemoglobin_gdl < 25),
    ADD COLUMN altitude_masl    SMALLINT
        CHECK (altitude_masl   >= 0 AND altitude_masl  <= 6000),
    ADD COLUMN corrected_hb_gdl DECIMAL(4,1) GENERATED ALWAYS AS (
        CASE
            WHEN hemoglobin_gdl IS NULL OR altitude_masl IS NULL
                THEN NULL
            WHEN altitude_masl < 1000
                THEN ROUND(hemoglobin_gdl::numeric, 1)
            WHEN altitude_masl < 2000
                THEN ROUND((hemoglobin_gdl - 0.5)::numeric, 1)
            WHEN altitude_masl < 3000
                THEN ROUND((hemoglobin_gdl - 1.1)::numeric, 1)
            WHEN altitude_masl < 4000
                THEN ROUND((hemoglobin_gdl - 1.9)::numeric, 1)
            WHEN altitude_masl < 4500
                THEN ROUND((hemoglobin_gdl - 2.7)::numeric, 1)
            ELSE    ROUND((hemoglobin_gdl - 3.5)::numeric, 1)
        END
    ) STORED,
    ADD COLUMN updated_at       TIMESTAMPTZ  DEFAULT NOW();
