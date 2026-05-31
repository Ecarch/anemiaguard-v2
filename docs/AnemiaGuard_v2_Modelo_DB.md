# AnemiaGuard v2 — Modelo de Base de Datos

> **Motor:** PostgreSQL 16 · **Instancia única** con 3 schemas lógicos · **2 usuarios de runtime**
>
> | Usuario | Schema propietario | Acceso lectura |
> |---|---|---|
> | `java_app` | `auth`, `clinical` | `ia` |
> | `python_ia` | `ia` | `clinical` |

---

## Diagrama ER completo

```mermaid
erDiagram

    %% ════════════════════════════════
    %% SCHEMA: auth
    %% ════════════════════════════════

    auth_users {
        uuid        id              PK
        varchar255  email           UK  "único, NOT NULL"
        varchar60   password_hash       "bcrypt"
        varchar200  full_name
        varchar20   phone
        boolean     is_active           "default true"
        timestamptz created_at
        timestamptz updated_at
    }

    auth_roles {
        serial      id              PK
        varchar50   name            UK  "ADMIN|SUPERVISOR|PROMOTOR|MEDICO|READONLY"
        text        description
    }

    auth_user_roles {
        uuid        id              PK
        uuid        user_id         FK
        int         role_id         FK
        timestamptz assigned_at
        uuid        assigned_by     FK  "nullable → auth.users"
    }

    auth_audit_logs {
        uuid        id              PK
        uuid        user_id         FK  "nullable"
        varchar100  action              "NOT NULL"
        varchar200  resource
        varchar45   ip_address
        varchar64   payload_hash
        timestamptz created_at          "append-only (trigger)"
    }

    auth_token_blacklist {
        uuid        id              PK
        varchar36   token_jti       UK  "JWT ID revocado"
        uuid        user_id         FK  "nullable"
        timestamptz expires_at
        timestamptz revoked_at
    }

    %% ════════════════════════════════
    %% SCHEMA: clinical
    %% ════════════════════════════════

    clinical_children {
        uuid        id              PK
        varchar36   codigo_nino     UK  "auto-generado"
        varchar100  first_name          "NOT NULL"
        varchar100  last_name           "NOT NULL"
        date        birth_date          "180–1080 días atrás (CHECK)"
        char1       sex                 "M|F (CHECK)"
        varchar100  district
        varchar100  zone
        uuid        promotor_id     FK  "→ auth.users"
        boolean     consent_given       "default false"
        timestamptz created_at
    }

    clinical_guardians {
        uuid        id              PK
        uuid        child_id        FK  "CASCADE DELETE"
        varchar200  full_name           "NOT NULL"
        varchar50   relationship        "madre|padre|abuela|abuelo|tio|otro"
        varchar20   phone
        varchar50   education_level
    }

    clinical_household_data {
        uuid        id              PK
        uuid        child_id        FK  "UNIQUE → 1 por niño"
        boolean     has_safe_water
        boolean     has_sanitation
        varchar50   housing_type
        smallint    family_size         "CHECK > 0"
        timestamptz created_at
    }

    clinical_visits {
        uuid        id              PK
        uuid        child_id        FK  "NOT NULL"
        uuid        promotor_id     FK  "→ auth.users, NOT NULL"
        date        visit_date          "default CURRENT_DATE"
        varchar20   status              "PENDIENTE|PENDIENTE_IA|COMPLETADO|ERROR_IA"
        decimal52   weight_kg           "CHECK 0 < x < 50"
        decimal51   height_cm           "CHECK 0 < x < 200"
        text        notes
        boolean     is_synced           "default false"
        uuid        sync_uuid       UK  "nullable, offline sync"
        timestamptz created_at
    }

    clinical_nutritional_data {
        uuid        id              PK
        uuid        visit_id        FK  "UNIQUE → 1 por visita"
        boolean     iron_supplementation
        date        last_supplement_date
        boolean     complementary_feeding
        boolean     diarrhea_last_2w
        boolean     parasitosis
        timestamptz created_at
    }

    clinical_outbox_events {
        uuid        id              PK
        varchar50   aggregate_type      "p.ej. 'Visit'"
        uuid        aggregate_id        "FK lógico al aggregate"
        varchar100  event_type          "p.ej. 'ANALIZAR_CONJUNTIVA'"
        jsonb       payload             "NOT NULL"
        timestamptz created_at          "NOT NULL"
        timestamptz published_at        "NULL = pendiente de publicar"
    }

    %% ════════════════════════════════
    %% SCHEMA: ia
    %% ════════════════════════════════

    ia_conjunctiva_images {
        uuid        id              PK
        uuid        visit_id        FK  "→ clinical.visits, NOT NULL"
        varchar64   filename_hash   UK  "hash del archivo"
        text        storage_path        "ruta en storage"
        decimal43   capture_quality_score  "0.000–1.000"
        boolean     is_valid
        timestamptz uploaded_at
    }

    ia_vision_assessments {
        uuid        id              PK
        uuid        visit_id        FK  "UNIQUE → 1 por visita"
        uuid        image_id        FK  "→ ia.conjunctiva_images"
        decimal43   pallor_score
        varchar20   pallor_level        "normal|leve|moderado|severo (CHECK)"
        decimal43   confidence_score
        text        description
        varchar50   model_version
        timestamptz assessed_at
    }

    ia_risk_classifications {
        uuid        id              PK
        uuid        visit_id        FK  "UNIQUE → 1 por visita"
        varchar20   risk_level          "bajo|moderado|alto (CHECK)"
        jsonb       determinant_factors "default '[]'"
        text        justification_text
        jsonb       normative_fragments "default '[]', GIN index"
        text        recommended_action
        varchar50   model_version
        timestamptz classified_at
    }

    ia_referrals {
        uuid        id              PK
        uuid        visit_id        FK  "→ clinical.visits"
        uuid        classification_id FK "→ ia.risk_classifications, nullable"
        uuid        referred_by_id  FK  "→ auth.users"
        varchar200  health_center
        text        referral_reason
        varchar20   status              "PENDIENTE|ATENDIDO|CANCELADO (CHECK)"
        timestamptz referred_at
        timestamptz attended_at
    }

    %% ════════════════════════════════
    %% RELACIONES — schema auth
    %% ════════════════════════════════

    auth_users            ||--o{ auth_user_roles       : "tiene roles"
    auth_roles            ||--o{ auth_user_roles       : "asignado a"
    auth_users            ||--o{ auth_audit_logs       : "genera logs"
    auth_users            ||--o{ auth_token_blacklist  : "tokens revocados"
    auth_users            ||--o{ auth_user_roles       : "assigned_by"

    %% ════════════════════════════════
    %% RELACIONES — schema clinical
    %% ════════════════════════════════

    auth_users            ||--o{ clinical_children     : "promotor registra"
    clinical_children     ||--o{ clinical_guardians    : "tiene guardianes"
    clinical_children     ||--o| clinical_household_data : "datos del hogar (1:1)"
    clinical_children     ||--o{ clinical_visits       : "tiene visitas"
    auth_users            ||--o{ clinical_visits       : "promotor realiza"
    clinical_visits       ||--o| clinical_nutritional_data : "datos nutricionales (1:1)"

    %% ════════════════════════════════
    %% RELACIONES — schema ia
    %% ════════════════════════════════

    clinical_visits       ||--o{ ia_conjunctiva_images    : "imágenes conjuntiva"
    clinical_visits       ||--o| ia_vision_assessments    : "evaluación visual (1:1)"
    clinical_visits       ||--o| ia_risk_classifications  : "clasificación riesgo (1:1)"
    ia_conjunctiva_images ||--o{ ia_vision_assessments    : "evaluada en"
    ia_risk_classifications ||--o{ ia_referrals           : "genera derivaciones"
    clinical_visits       ||--o{ ia_referrals             : "derivaciones"
    auth_users            ||--o{ ia_referrals             : "referido por"
```

---

## Schemas y propósito

### `auth` — Gestión de identidad *(ms-anemiguard)*

| Tabla | Propósito |
|---|---|
| `users` | Usuarios del sistema con bcrypt password |
| `roles` | 5 roles: ADMIN, SUPERVISOR, PROMOTOR, MEDICO, READONLY |
| `user_roles` | Tabla pivote N:M con auditoría de quién asignó el rol |
| `audit_logs` | Log inmutable de acciones (trigger PostgreSQL impide UPDATE/DELETE) |
| `token_blacklist` | JTI de tokens revocados (logout/refresh) |

### `clinical` — Datos clínicos *(ms-patient)*

| Tabla | Propósito |
|---|---|
| `children` | Niños empadronados (6–36 meses, verificado por CHECK constraint en DB) |
| `guardians` | Madres/padres/tutores del niño (0 o más por niño) |
| `household_data` | Condiciones del hogar — máximo 1 por niño (UNIQUE) |
| `visits` | Visitas de campo con ciclo de vida: PENDIENTE → PENDIENTE_IA → COMPLETADO |
| `nutritional_data` | Datos nutricionales de la visita — máximo 1 por visita (UNIQUE) |
| `outbox_events` | Eventos pendientes de publicar en Redis Streams (Outbox Pattern) |

### `ia` — Resultados de IA *(escrito por python_ia, leído por java_app)*

| Tabla | Propósito |
|---|---|
| `conjunctiva_images` | Metadata de imagen subida + score de calidad + validación |
| `vision_assessments` | Evaluación de palidez conjuntival por el modelo de visión |
| `risk_classifications` | Clasificación de riesgo de anemia: bajo / moderado / alto |
| `referrals` | Derivaciones generadas automáticamente cuando risk_level = 'alto' |

---

## Ciclo de vida de una visita

```
clinical.visits.status:

  PENDIENTE        ←── registrarVisita (ms-patient)
       │
       │  PUT /visitas/{id}/completar
       ▼
  PENDIENTE_IA     ←── CompletarVisitaUseCase
       │                + OutboxEvent creado en la MISMA transacción
       │
       │  OutboxPublisher @Scheduled → ia.jobs (Redis Stream)
       │  Python worker procesa → ia.results (Redis Stream)
       │  IaResultConsumer @Scheduled lee ia.results
       ▼
  COMPLETADO       ←── IaRecordProcessor (REQUIRES_NEW por record)
       │
       │  Si risk_level = 'alto':
       │    → RiskClassifiedEvent (Spring ApplicationEvent)
       │    → CrearDerivacionUseCase (@EventListener)
       ▼
  ia.referrals     ←── Derivación guardada automáticamente
```

---

## Constraints y reglas de negocio en DB

| Regla | Dónde está |
|---|---|
| Niño debe tener 180–1080 días de vida | CHECK en `clinical.children.birth_date` |
| Solo M o F para sexo | CHECK en `clinical.children.sex` |
| Un solo registro de hogar por niño | UNIQUE en `clinical.household_data.child_id` |
| Un solo registro nutricional por visita | UNIQUE en `clinical.nutritional_data.visit_id` |
| Una sola evaluación visual por visita | UNIQUE en `ia.vision_assessments.visit_id` |
| Una sola clasificación de riesgo por visita | UNIQUE en `ia.risk_classifications.visit_id` |
| Pallor level solo acepta 4 valores | CHECK en `ia.vision_assessments.pallor_level` |
| Risk level solo acepta 3 valores | CHECK en `ia.risk_classifications.risk_level` |
| Estado de derivación solo 3 valores | CHECK en `ia.referrals.status` |
| audit_logs es append-only | TRIGGER `trg_audit_immutable` en PostgreSQL |
| sync_uuid único (idempotencia offline) | UNIQUE en `clinical.visits.sync_uuid` |
| email único por usuario | UNIQUE en `auth.users.email` |
| Un usuario no puede tener el mismo rol dos veces | UNIQUE `(user_id, role_id)` en `auth.user_roles` |

---

## Índices clave

| Índice | Tabla | Uso |
|---|---|---|
| `idx_users_email` | auth.users | Login por email |
| `idx_user_roles_user` | auth.user_roles | Cargar roles al autenticar |
| `idx_token_blacklist_jti` | auth.token_blacklist | Verificar token revocado en cada request |
| `idx_audit_logs_user` | auth.audit_logs | Auditoría por usuario + fecha |
| `idx_children_promotor` | clinical.children | Row-level RBAC para PROMOTOR |
| `idx_children_zone` | clinical.children | Búsqueda y reportes por zona |
| `idx_visits_child` | clinical.visits | Historial de visitas de un niño |
| `idx_visits_sync_uuid` | clinical.visits | Idempotencia sync offline (partial) |
| `idx_outbox_unpublished` | clinical.outbox_events | **Partial index** `WHERE published_at IS NULL` |
| `idx_risk_fragments` | ia.risk_classifications | GIN — búsqueda en JSONB normative_fragments |
| `idx_referrals_status` | ia.referrals | Consultas por estado de derivación |

---

*AnemiaGuard v2 · Modelo de base de datos · Sprint 1 · 2026-05-30*
