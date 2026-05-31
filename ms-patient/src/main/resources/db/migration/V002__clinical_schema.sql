-- ─── Clinical schema — Sprint 1 ──────────────────────────────────────────────
-- Depends on V001 (auth.users must exist).
-- All tables live in the clinical schema (java_app owns this schema).

CREATE TABLE clinical.children (
  id            UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  codigo_nino   VARCHAR(36) UNIQUE DEFAULT uuid_generate_v4()::text,
  first_name    VARCHAR(100) NOT NULL,
  last_name     VARCHAR(100) NOT NULL,
  birth_date    DATE NOT NULL CHECK (
    birth_date >= CURRENT_DATE - INTERVAL '1080 days' AND
    birth_date <= CURRENT_DATE - INTERVAL '180 days'
  ),
  sex           CHAR(1) NOT NULL CHECK(sex IN ('M','F')),
  district      VARCHAR(100),
  zone          VARCHAR(100),
  promotor_id   UUID REFERENCES auth.users(id),
  consent_given BOOLEAN NOT NULL DEFAULT false,
  created_at    TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE clinical.guardians (
  id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  child_id        UUID NOT NULL REFERENCES clinical.children(id) ON DELETE CASCADE,
  full_name       VARCHAR(200) NOT NULL,
  relationship    VARCHAR(50) CHECK(relationship IN ('madre','padre','abuela','abuelo','tio','otro')),
  phone           VARCHAR(20),
  education_level VARCHAR(50)
);

CREATE TABLE clinical.household_data (
  id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  child_id        UUID UNIQUE NOT NULL REFERENCES clinical.children(id),
  has_safe_water  BOOLEAN,
  has_sanitation  BOOLEAN,
  housing_type    VARCHAR(50),
  family_size     SMALLINT CHECK(family_size > 0),
  created_at      TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE clinical.visits (
  id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  child_id    UUID NOT NULL REFERENCES clinical.children(id),
  promotor_id UUID NOT NULL REFERENCES auth.users(id),
  visit_date  DATE NOT NULL DEFAULT CURRENT_DATE,
  status      VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
  weight_kg   DECIMAL(5,2) CHECK(weight_kg > 0 AND weight_kg < 50),
  height_cm   DECIMAL(5,1) CHECK(height_cm > 0 AND height_cm < 200),
  notes       TEXT,
  is_synced   BOOLEAN DEFAULT false,
  sync_uuid   UUID UNIQUE,
  created_at  TIMESTAMPTZ DEFAULT NOW()
);

CREATE TABLE clinical.nutritional_data (
  id                    UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
  visit_id              UUID UNIQUE NOT NULL REFERENCES clinical.visits(id),
  iron_supplementation  BOOLEAN,
  last_supplement_date  DATE,
  complementary_feeding BOOLEAN,
  diarrhea_last_2w      BOOLEAN,
  parasitosis           BOOLEAN,
  created_at            TIMESTAMPTZ DEFAULT NOW()
);

CREATE INDEX idx_children_promotor ON clinical.children(promotor_id);
CREATE INDEX idx_children_zone     ON clinical.children(zone, district);
CREATE INDEX idx_visits_child      ON clinical.visits(child_id, visit_date DESC);
CREATE INDEX idx_visits_promotor   ON clinical.visits(promotor_id);
CREATE INDEX idx_visits_sync_uuid  ON clinical.visits(sync_uuid) WHERE sync_uuid IS NOT NULL;
