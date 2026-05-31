-- ─── IA results schema — Sprint 1 ────────────────────────────────────────────
-- Depends on V002 (clinical.visits must exist).
-- Tables live in the ia schema (python_ia owns this schema at runtime).
-- Bootstrap: Java creates the structure here for Sprint 0.
-- Sprint 1+: Python manages ia schema via Alembic; this migration becomes read-only.

CREATE TABLE ia.conjunctiva_images (
  id                    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  visit_id              UUID NOT NULL REFERENCES clinical.visits(id),
  filename_hash         VARCHAR(64) UNIQUE NOT NULL,
  storage_path          TEXT NOT NULL,
  capture_quality_score DECIMAL(4,3) CHECK(capture_quality_score >= 0 AND capture_quality_score <= 1),
  is_valid              BOOLEAN,
  uploaded_at           TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE ia.vision_assessments (
  id               UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  visit_id         UUID UNIQUE NOT NULL REFERENCES clinical.visits(id),
  image_id         UUID NOT NULL REFERENCES ia.conjunctiva_images(id),
  pallor_score     DECIMAL(4,3),
  pallor_level     VARCHAR(20) NOT NULL CHECK(pallor_level IN ('normal','leve','moderado','severo')),
  confidence_score DECIMAL(4,3),
  description      TEXT,
  model_version    VARCHAR(50),
  assessed_at      TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE ia.risk_classifications (
  id                   UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  visit_id             UUID UNIQUE NOT NULL REFERENCES clinical.visits(id),
  risk_level           VARCHAR(20) NOT NULL CHECK(risk_level IN ('bajo','moderado','alto')),
  determinant_factors  JSONB NOT NULL DEFAULT '[]',
  justification_text   TEXT,
  normative_fragments  JSONB NOT NULL DEFAULT '[]',
  recommended_action   TEXT,
  model_version        VARCHAR(50),
  classified_at        TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE ia.referrals (
  id                UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  visit_id          UUID NOT NULL REFERENCES clinical.visits(id),
  classification_id UUID REFERENCES ia.risk_classifications(id),
  referred_by_id    UUID NOT NULL REFERENCES auth.users(id),
  health_center     VARCHAR(200),
  referral_reason   TEXT,
  status            VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE'
                    CHECK(status IN ('PENDIENTE','ATENDIDO','CANCELADO')),
  referred_at       TIMESTAMPTZ DEFAULT NOW(),
  attended_at       TIMESTAMPTZ
);

CREATE INDEX idx_images_visit          ON ia.conjunctiva_images(visit_id);
CREATE INDEX idx_assessments_visit     ON ia.vision_assessments(visit_id);
CREATE INDEX idx_classifications_visit ON ia.risk_classifications(visit_id);
CREATE INDEX idx_referrals_status      ON ia.referrals(status, referred_at DESC);
CREATE INDEX idx_risk_fragments        ON ia.risk_classifications USING GIN(normative_fragments);
CREATE INDEX idx_risk_factors          ON ia.risk_classifications USING GIN(determinant_factors);
