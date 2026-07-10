-- =============================================================================
-- AnemiaGuard v2 — Datos de Prueba v3 (seed_dev.sql)
-- =============================================================================
-- Ejecutar:
--   Get-Content "X:\JAVA 2026\anemiaguard-v2\seed_dev.sql" | docker exec -i anemiaguard-postgres psql -U postgres -d anemiaguard
--
-- USUARIOS DE PRUEBA:
--   superadmin@test.ag / SuperAdmin2024!  → rol SUPER_ADMIN
--   promotor@test.ag   / Promotor2024!   → rol PROMOTOR
--   promotor2@test.ag  / Promotor2024!   → rol PROMOTOR (zona Norte)
--   medico@test.ag     / Medico2024!     → rol MEDICO
--   supervisor@test.ag / Admin2024!      → rol SUPERVISOR
-- =============================================================================

\echo '>>> Limpiando datos previos...'
TRUNCATE TABLE auth.users CASCADE;
TRUNCATE TABLE clinical.outbox_events;

-- ─── Roles ────────────────────────────────────────────────────────────────────
INSERT INTO auth.roles (name, description)
VALUES ('SUPER_ADMIN', 'Super Administrador — acceso total al sistema')
ON CONFLICT (name) DO NOTHING;

-- =============================================================================
-- USUARIOS
-- =============================================================================
\echo '>>> Insertando usuarios...'
INSERT INTO auth.users (id, email, password_hash, full_name, phone, is_active) VALUES
  ('00000000-0000-0000-0000-000000000001',
   'superadmin@test.ag',
   auth.crypt('SuperAdmin2024!', auth.gen_salt('bf', 10)),
   'Carlos Admin Torres', '+51999000001', true),

  ('11111111-0000-0000-0000-000000000001',
   'promotor@test.ag',
   auth.crypt('Promotor2024!', auth.gen_salt('bf', 10)),
   'María Quispe Huanca', '+51987654321', true),

  ('11111111-0000-0000-0000-000000000002',
   'promotor2@test.ag',
   auth.crypt('Promotor2024!', auth.gen_salt('bf', 10)),
   'Pedro Flores Condori', '+51976543210', true),

  ('22222222-0000-0000-0000-000000000001',
   'medico@test.ag',
   auth.crypt('Medico2024!', auth.gen_salt('bf', 10)),
   'Dr. Juan Ccopa Mamani', '+51912345678', true),

  ('33333333-0000-0000-0000-000000000001',
   'supervisor@test.ag',
   auth.crypt('Admin2024!', auth.gen_salt('bf', 10)),
   'Rosa Condori Apaza', '+51967891234', true);

INSERT INTO auth.user_roles (user_id, role_id)
SELECT '00000000-0000-0000-0000-000000000001'::uuid, id FROM auth.roles WHERE name = 'SUPER_ADMIN'
UNION ALL
SELECT '00000000-0000-0000-0000-000000000001'::uuid, id FROM auth.roles WHERE name = 'ADMIN'
UNION ALL
SELECT '11111111-0000-0000-0000-000000000001'::uuid, id FROM auth.roles WHERE name = 'PROMOTOR'
UNION ALL
SELECT '11111111-0000-0000-0000-000000000002'::uuid, id FROM auth.roles WHERE name = 'PROMOTOR'
UNION ALL
SELECT '22222222-0000-0000-0000-000000000001'::uuid, id FROM auth.roles WHERE name = 'MEDICO'
UNION ALL
SELECT '33333333-0000-0000-0000-000000000001'::uuid, id FROM auth.roles WHERE name = 'SUPERVISOR';

-- =============================================================================
-- NIÑOS (13) — columnas actuales: comunidad + ubigeo_codigo (sin district/zone)
-- Restricción CHECK: birth_date entre CURRENT_DATE-1080d y CURRENT_DATE-180d
-- Ubigeos: 061001=San Marcos(Caj), 021001=Huari(Anc), 020101=Huaraz(Anc),
--          150101=Lima, 150132=SJL, 150143=VillaMaría
-- =============================================================================
\echo '>>> Insertando niños...'
INSERT INTO clinical.children
  (id, codigo_nino, first_name, last_name, birth_date, sex,
   ubigeo_codigo, comunidad, promotor_id, consent_given)
VALUES
  -- Promotor 1 (María Quispe) ────────────────────────────────────────────────
  ('aaaaaaaa-0000-0000-0000-000000000001', 'AG-2024-001',
   'Lucía',    'Torres Huanca',   '2024-08-15', 'F',
   '061001', 'Alto Andino',       '11111111-0000-0000-0000-000000000001', true),

  ('aaaaaaaa-0000-0000-0000-000000000002', 'AG-2024-002',
   'Miguel',   'Huanca Quispe',   '2024-03-20', 'M',
   '061001', 'Centro',            '11111111-0000-0000-0000-000000000001', true),

  ('aaaaaaaa-0000-0000-0000-000000000003', 'AG-2024-003',
   'Sofía',    'Mamani Condori',  '2023-11-10', 'F',
   '021001', 'Valle',             '11111111-0000-0000-0000-000000000001', true),

  ('aaaaaaaa-0000-0000-0000-000000000004', 'AG-2024-004',
   'Carlos',   'Apaza Torres',    '2025-01-05', 'M',
   '021001', 'Alto Andino',       '11111111-0000-0000-0000-000000000001', true),

  ('aaaaaaaa-0000-0000-0000-000000000005', 'AG-2024-005',
   'Ana',      'Quispe Flores',   '2025-05-01', 'F',
   '061001', 'Sur',               '11111111-0000-0000-0000-000000000001', false),

  -- Promotor 2 (Pedro Flores) ────────────────────────────────────────────────
  ('aaaaaaaa-0000-0000-0000-000000000006', 'AG-2024-006',
   'Valentina','Ríos Paredes',    '2024-12-01', 'F',
   '020101', 'Sector Norte',      '11111111-0000-0000-0000-000000000002', true),

  ('aaaaaaaa-0000-0000-0000-000000000007', 'AG-2024-007',
   'Sebastián','Cáceres Luna',    '2024-06-15', 'M',
   '020101', 'Sector Norte',      '11111111-0000-0000-0000-000000000002', true),

  ('aaaaaaaa-0000-0000-0000-000000000008', 'AG-2024-008',
   'Camila',   'Vargas Soto',     '2023-12-10', 'F',
   '020101', 'Pampas',            '11111111-0000-0000-0000-000000000002', true),

  ('aaaaaaaa-0000-0000-0000-000000000009', 'AG-2024-009',
   'Matías',   'Díaz Herrera',    '2025-06-01', 'M',
   '020101', 'Pampas',            '11111111-0000-0000-0000-000000000002', true),

  ('aaaaaaaa-0000-0000-0000-000000000010', 'AG-2024-010',
   'Isabella', 'Mendoza Cruz',    '2023-07-20', 'F',
   '020101', 'Sector Norte',      '11111111-0000-0000-0000-000000000002', true),

  -- Sin promotor asignado (Lima) ─────────────────────────────────────────────
  ('aaaaaaaa-0000-0000-0000-000000000011', 'AG-2024-011',
   'Tomás',    'Gutiérrez Paz',   '2025-09-15', 'M',
   '150132', 'Este',              '11111111-0000-0000-0000-000000000001', true),

  ('aaaaaaaa-0000-0000-0000-000000000012', 'AG-2024-012',
   'Valentina','Ortega Ramos',    '2024-10-01', 'F',
   '150101', 'Centro',            '11111111-0000-0000-0000-000000000002', false),

  ('aaaaaaaa-0000-0000-0000-000000000013', 'AG-2024-013',
   'Santiago', 'Palacios Vega',   '2025-03-01', 'M',
   '150143', 'Sur',               '11111111-0000-0000-0000-000000000001', true);

-- =============================================================================
-- TUTORES — V005 agregó dni, email, is_primary (nullable/default)
-- =============================================================================
INSERT INTO clinical.guardians
  (child_id, full_name, relationship, phone, education_level, is_primary)
VALUES
  ('aaaaaaaa-0000-0000-0000-000000000001', 'Carmen Huanca Flores', 'madre',  '+51998001001', 'primaria',   true),
  ('aaaaaaaa-0000-0000-0000-000000000002', 'Pedro Huanca Quispe',  'padre',  '+51998002002', 'secundaria', true),
  ('aaaaaaaa-0000-0000-0000-000000000003', 'Elena Condori Mamani', 'madre',  '+51998003003', 'superior',   true),
  ('aaaaaaaa-0000-0000-0000-000000000004', 'Felipa Torres Apaza',  'abuela', '+51998004004', 'ninguna',    true),
  ('aaaaaaaa-0000-0000-0000-000000000005', 'Julia Flores Quispe',  'madre',  NULL,           'primaria',   true),
  ('aaaaaaaa-0000-0000-0000-000000000006', 'Lucero Paredes Ríos',  'madre',  '+51998006006', 'secundaria', true),
  ('aaaaaaaa-0000-0000-0000-000000000007', 'Roberto Cáceres Díaz', 'padre',  '+51998007007', 'secundaria', true),
  ('aaaaaaaa-0000-0000-0000-000000000008', 'Marta Soto Vargas',    'madre',  '+51998008008', 'superior',   true),
  ('aaaaaaaa-0000-0000-0000-000000000009', 'Luis Herrera Díaz',    'padre',  '+51998009009', 'primaria',   true),
  ('aaaaaaaa-0000-0000-0000-000000000010', 'Rosa Cruz Mendoza',    'abuela', '+51998010010', 'ninguna',    true),
  ('aaaaaaaa-0000-0000-0000-000000000011', 'Gloria Paz Torres',    'madre',  '+51998011011', 'primaria',   true),
  ('aaaaaaaa-0000-0000-0000-000000000012', 'Fernando Ramos Ortega','padre',  NULL,           'secundaria', true),
  ('aaaaaaaa-0000-0000-0000-000000000013', 'Patricia Vega Ruiz',   'madre',  '+51998013013', 'superior',   true);

-- =============================================================================
-- DATOS DOMICILIARIOS
-- =============================================================================
INSERT INTO clinical.household_data
  (child_id, has_safe_water, has_sanitation, housing_type, family_size)
VALUES
  ('aaaaaaaa-0000-0000-0000-000000000001', false, false, 'adobe',          7),
  ('aaaaaaaa-0000-0000-0000-000000000002', true,  false, 'adobe',          5),
  ('aaaaaaaa-0000-0000-0000-000000000003', true,  true,  'material noble', 4),
  ('aaaaaaaa-0000-0000-0000-000000000004', false, false, 'madera',         8),
  ('aaaaaaaa-0000-0000-0000-000000000005', true,  false, 'adobe',          6),
  ('aaaaaaaa-0000-0000-0000-000000000006', false, false, 'adobe',          9),
  ('aaaaaaaa-0000-0000-0000-000000000007', true,  false, 'madera',         6),
  ('aaaaaaaa-0000-0000-0000-000000000008', true,  true,  'material noble', 3),
  ('aaaaaaaa-0000-0000-0000-000000000009', false, true,  'adobe',          7),
  ('aaaaaaaa-0000-0000-0000-000000000010', false, false, 'madera',        10),
  ('aaaaaaaa-0000-0000-0000-000000000011', true,  true,  'material noble', 4),
  ('aaaaaaaa-0000-0000-0000-000000000012', true,  false, 'adobe',          5),
  ('aaaaaaaa-0000-0000-0000-000000000013', true,  true,  'material noble', 3);

-- =============================================================================
-- VISITAS — V005 agregó hemoglobin_gdl, altitude_masl, corrected_hb_gdl(generated)
-- Altitudes: San Marcos/Cajamarca ~2950m, Huari/Ancash ~3150m, Huaraz ~3090m, Lima ~150m
-- corrected_hb_gdl se calcula automáticamente por PostgreSQL
-- =============================================================================
\echo '>>> Insertando visitas...'
INSERT INTO clinical.visits
  (id, child_id, promotor_id, visit_date, status,
   weight_kg, height_cm, hemoglobin_gdl, altitude_masl,
   notes, is_synced, sync_uuid)
VALUES
  -- Lucía (1) — anemia severa, San Marcos 2950m → corrected = 7.2-1.9 = 5.3
  ('bbbbbbbb-0000-0000-0000-000000000001',
   'aaaaaaaa-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000001',
   '2026-06-01', 'COMPLETADO', 8.5, 72.0, 7.2, 2950,
   'Niña pálida, inapetente. Madre reporta poco consumo de carne.',
   true, gen_random_uuid()),

  -- Miguel (2) — anemia moderada, San Marcos 2950m → corrected = 9.8-1.9 = 7.9
  ('bbbbbbbb-0000-0000-0000-000000000002',
   'aaaaaaaa-0000-0000-0000-000000000002', '11111111-0000-0000-0000-000000000001',
   '2026-06-03', 'COMPLETADO', 9.2, 76.5, 9.8, 2950,
   'Niño con diarrea reciente. Leve palidez conjuntival.',
   true, gen_random_uuid()),

  -- Sofía (3) — normal, Huari 3150m → corrected = 12.5-1.9 = 10.6
  ('bbbbbbbb-0000-0000-0000-000000000003',
   'aaaaaaaa-0000-0000-0000-000000000003', '11111111-0000-0000-0000-000000000001',
   '2026-06-05', 'COMPLETADO', 11.0, 82.3, 12.5, 3150,
   'Niña con buen estado nutricional.',
   true, gen_random_uuid()),

  -- Carlos (4) — pendiente IA, Huari 3150m
  ('bbbbbbbb-0000-0000-0000-000000000004',
   'aaaaaaaa-0000-0000-0000-000000000004', '11111111-0000-0000-0000-000000000001',
   '2026-06-07', 'PENDIENTE', 7.8, 68.0, 8.1, 3150,
   'Imagen capturada. En espera de análisis IA.',
   false, NULL),

  -- Lucía (1) segunda visita seguimiento
  ('bbbbbbbb-0000-0000-0000-000000000005',
   'aaaaaaaa-0000-0000-0000-000000000001', '11111111-0000-0000-0000-000000000001',
   '2026-06-15', 'PENDIENTE', 8.6, 72.2, 7.4, 2950,
   'Seguimiento post-derivación. Pendiente de subir.',
   false, NULL),

  -- Valentina (6) — anemia severa, Huaraz 3090m → corrected = 7.0-1.9 = 5.1
  ('bbbbbbbb-0000-0000-0000-000000000006',
   'aaaaaaaa-0000-0000-0000-000000000006', '11111111-0000-0000-0000-000000000002',
   '2026-06-02', 'COMPLETADO', 7.9, 71.0, 7.0, 3090,
   'Palidez severa, sin suplementación. Familia numerosa en zona sin agua segura.',
   true, gen_random_uuid()),

  -- Sebastián (7) — moderado, Huaraz 3090m → corrected = 9.5-1.9 = 7.6
  ('bbbbbbbb-0000-0000-0000-000000000007',
   'aaaaaaaa-0000-0000-0000-000000000007', '11111111-0000-0000-0000-000000000002',
   '2026-06-04', 'COMPLETADO', 10.1, 80.0, 9.5, 3090,
   'Palidez leve-moderada. Complementación alimentaria irregular.',
   true, gen_random_uuid()),

  -- Camila (8) — normal, Huaraz 3090m → corrected = 13.0-1.9 = 11.1
  ('bbbbbbbb-0000-0000-0000-000000000008',
   'aaaaaaaa-0000-0000-0000-000000000008', '11111111-0000-0000-0000-000000000002',
   '2026-06-06', 'COMPLETADO', 12.5, 88.0, 13.0, 3090,
   'Niña en buen estado. Suplementación activa y dieta variada.',
   true, gen_random_uuid()),

  -- Matías (9) — primera visita, Huaraz 3090m
  ('bbbbbbbb-0000-0000-0000-000000000009',
   'aaaaaaaa-0000-0000-0000-000000000009', '11111111-0000-0000-0000-000000000002',
   '2026-06-08', 'PENDIENTE', 8.0, 70.5, 9.0, 3090,
   'Primera visita. No se pudo capturar imagen por llanto del niño.',
   false, NULL),

  -- Isabella (10) — emergencia, Huaraz 3090m → corrected = 6.5-1.9 = 4.6
  ('bbbbbbbb-0000-0000-0000-000000000010',
   'aaaaaaaa-0000-0000-0000-000000000010', '11111111-0000-0000-0000-000000000002',
   '2026-06-01', 'COMPLETADO', 11.5, 90.0, 6.5, 3090,
   'Palidez severa extrema. Parasitosis + sin agua segura + familia 10 personas. URGENTE.',
   true, gen_random_uuid()),

  -- Tomás (11) — moderado, Lima 150m → corrected = 9.3-0 = 9.3
  ('bbbbbbbb-0000-0000-0000-000000000011',
   'aaaaaaaa-0000-0000-0000-000000000011', '11111111-0000-0000-0000-000000000001',
   '2026-06-05', 'COMPLETADO', 7.2, 65.0, 9.3, 150,
   'Niño con palidez moderada. Primer control post-parto.',
   true, gen_random_uuid()),

  -- Santiago (13) — normal, Lima 150m → corrected = 12.0-0 = 12.0
  ('bbbbbbbb-0000-0000-0000-000000000013',
   'aaaaaaaa-0000-0000-0000-000000000013', '11111111-0000-0000-0000-000000000001',
   '2026-06-07', 'COMPLETADO', 9.8, 76.0, 12.0, 150,
   'Buen estado general. Suplementación preventiva activa.',
   true, gen_random_uuid());

-- =============================================================================
-- DATOS NUTRICIONALES
-- =============================================================================
INSERT INTO clinical.nutritional_data
  (visit_id, iron_supplementation, last_supplement_date, complementary_feeding, diarrhea_last_2w, parasitosis)
VALUES
  ('bbbbbbbb-0000-0000-0000-000000000001', false, NULL,         false, false, true),
  ('bbbbbbbb-0000-0000-0000-000000000002', true,  '2026-05-15', true,  true,  false),
  ('bbbbbbbb-0000-0000-0000-000000000003', true,  '2026-06-01', true,  false, false),
  ('bbbbbbbb-0000-0000-0000-000000000006', false, NULL,         false, false, true),
  ('bbbbbbbb-0000-0000-0000-000000000007', true,  '2026-05-20', true,  false, false),
  ('bbbbbbbb-0000-0000-0000-000000000008', true,  '2026-06-05', true,  false, false),
  ('bbbbbbbb-0000-0000-0000-000000000010', false, NULL,         false, true,  true),
  ('bbbbbbbb-0000-0000-0000-000000000011', true,  '2026-05-10', false, false, false),
  ('bbbbbbbb-0000-0000-0000-000000000013', true,  '2026-06-01', true,  false, false);

-- =============================================================================
-- IMÁGENES CONJUNTIVALES
-- =============================================================================
\echo '>>> Insertando imágenes y análisis IA...'
INSERT INTO ia.conjunctiva_images
  (id, visit_id, filename_hash, storage_path, capture_quality_score, is_valid)
VALUES
  ('cccccccc-0000-0000-0000-000000000001',
   'bbbbbbbb-0000-0000-0000-000000000001',
   'a1b2c3d4e5f6a7b8a1b2c3d4e5f6a7b8a1b2c3d4e5f6a7b8a1b2c3d4e5f6a7b8',
   'uploads/conjuntiva/2026-06-01/lucia_001.jpg', 0.921, true),
  ('cccccccc-0000-0000-0000-000000000002',
   'bbbbbbbb-0000-0000-0000-000000000002',
   'b2c3d4e5f6a7b8c9b2c3d4e5f6a7b8c9b2c3d4e5f6a7b8c9b2c3d4e5f6a7b8c9',
   'uploads/conjunctiva/2026-06-03/miguel_001.jpg', 0.876, true),
  ('cccccccc-0000-0000-0000-000000000003',
   'bbbbbbbb-0000-0000-0000-000000000003',
   'c3d4e5f6a7b8c9d0c3d4e5f6a7b8c9d0c3d4e5f6a7b8c9d0c3d4e5f6a7b8c9d0',
   'uploads/conjunctiva/2026-06-05/sofia_001.jpg', 0.955, true),
  ('cccccccc-0000-0000-0000-000000000004',
   'bbbbbbbb-0000-0000-0000-000000000004',
   'd4e5f6a7b8c9d0e1d4e5f6a7b8c9d0e1d4e5f6a7b8c9d0e1d4e5f6a7b8c9d0e1',
   'uploads/conjunctiva/2026-06-07/carlos_001.jpg', 0.703, NULL),
  ('cccccccc-0000-0000-0000-000000000006',
   'bbbbbbbb-0000-0000-0000-000000000006',
   'e5f6a7b8c9d0e1f2e5f6a7b8c9d0e1f2e5f6a7b8c9d0e1f2e5f6a7b8c9d0e1f2',
   'uploads/conjuntiva/2026-06-02/valentina_001.jpg', 0.898, true),
  ('cccccccc-0000-0000-0000-000000000007',
   'bbbbbbbb-0000-0000-0000-000000000007',
   'f6a7b8c9d0e1f2a3f6a7b8c9d0e1f2a3f6a7b8c9d0e1f2a3f6a7b8c9d0e1f2a3',
   'uploads/conjuntiva/2026-06-04/sebastian_001.jpg', 0.841, true),
  ('cccccccc-0000-0000-0000-000000000008',
   'bbbbbbbb-0000-0000-0000-000000000008',
   'a7b8c9d0e1f2a3b4a7b8c9d0e1f2a3b4a7b8c9d0e1f2a3b4a7b8c9d0e1f2a3b4',
   'uploads/conjuntiva/2026-06-06/camila_001.jpg', 0.971, true),
  ('cccccccc-0000-0000-0000-000000000010',
   'bbbbbbbb-0000-0000-0000-000000000010',
   'b8c9d0e1f2a3b4c5b8c9d0e1f2a3b4c5b8c9d0e1f2a3b4c5b8c9d0e1f2a3b4c5',
   'uploads/conjuntiva/2026-06-01/isabella_001.jpg', 0.934, true),
  ('cccccccc-0000-0000-0000-000000000011',
   'bbbbbbbb-0000-0000-0000-000000000011',
   'c9d0e1f2a3b4c5d6c9d0e1f2a3b4c5d6c9d0e1f2a3b4c5d6c9d0e1f2a3b4c5d6',
   'uploads/conjuntiva/2026-06-05/tomas_001.jpg', 0.812, true),
  ('cccccccc-0000-0000-0000-000000000013',
   'bbbbbbbb-0000-0000-0000-000000000013',
   'd0e1f2a3b4c5d6e7d0e1f2a3b4c5d6e7d0e1f2a3b4c5d6e7d0e1f2a3b4c5d6e7',
   'uploads/conjuntiva/2026-06-07/santiago_001.jpg', 0.948, true);

-- =============================================================================
-- VALORACIONES VISUALES IA
-- =============================================================================
INSERT INTO ia.vision_assessments
  (visit_id, image_id, pallor_score, pallor_level, confidence_score, description, model_version)
VALUES
  ('bbbbbbbb-0000-0000-0000-000000000001', 'cccccccc-0000-0000-0000-000000000001',
   0.847, 'severo', 0.933,
   'Palidez conjuntival severa. Eritema significativamente reducido. Altamente sugestivo de anemia.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000002', 'cccccccc-0000-0000-0000-000000000002',
   0.532, 'moderado', 0.887,
   'Palidez conjuntival moderada. Posible deficiencia de hierro.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000003', 'cccccccc-0000-0000-0000-000000000003',
   0.112, 'normal', 0.962,
   'Coloración conjuntival dentro de parámetros normales. Sin signos de palidez.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000006', 'cccccccc-0000-0000-0000-000000000006',
   0.812, 'severo', 0.911,
   'Palidez severa. Eritema casi ausente. Requiere atención inmediata.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000007', 'cccccccc-0000-0000-0000-000000000007',
   0.491, 'moderado', 0.859,
   'Palidez moderada. Requiere seguimiento y refuerzo nutricional.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000008', 'cccccccc-0000-0000-0000-000000000008',
   0.088, 'normal', 0.978,
   'Excelente coloración conjuntival. Sin riesgo aparente.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000010', 'cccccccc-0000-0000-0000-000000000010',
   0.931, 'severo', 0.956,
   'Palidez conjuntival extrema. Caso más severo del período. Derivación urgente.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000011', 'cccccccc-0000-0000-0000-000000000011',
   0.478, 'moderado', 0.844,
   'Palidez moderada en niño de 9 meses. Suplementación irregular.', 'ag-model-v1.2'),
  ('bbbbbbbb-0000-0000-0000-000000000013', 'cccccccc-0000-0000-0000-000000000013',
   0.095, 'normal', 0.971,
   'Sin palidez. Niño con adecuada coloración conjuntival.', 'ag-model-v1.2');

-- =============================================================================
-- CLASIFICACIONES DE RIESGO
-- =============================================================================
INSERT INTO ia.risk_classifications
  (id, visit_id, risk_level, determinant_factors, justification_text, normative_fragments, recommended_action, model_version)
VALUES
  ('dddddddd-0000-0000-0000-000000000001',
   'bbbbbbbb-0000-0000-0000-000000000001', 'alto',
   '["palidez_severa","sin_suplementacion","parasitosis","sin_agua_segura","familia_numerosa"]',
   'Palidez conjuntival severa (0.847) con ausencia de suplementación, parasitosis confirmada y condiciones precarias.',
   '[{"codigo":"RM-250-2017","articulo":"Art. 8.3","texto":"Niños con sospecha de anemia severa deben ser referidos de inmediato."}]',
   'Derivar inmediatamente al Centro de Salud San Marcos para hemograma urgente.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000002',
   'bbbbbbbb-0000-0000-0000-000000000002', 'moderado',
   '["palidez_moderada","diarrea_reciente","sin_saneamiento"]',
   'Palidez moderada asociada a diarrea y saneamiento inadecuado.',
   '[{"codigo":"RM-250-2017","articulo":"Art. 7.1","texto":"Casos moderados requieren control en 15 días."}]',
   'Reforzar suplementación de hierro. Control en 15 días.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000003',
   'bbbbbbbb-0000-0000-0000-000000000003', 'bajo',
   '["palidez_normal","suplementacion_activa","alimentacion_complementaria"]',
   'Sin indicadores de riesgo. Buenas condiciones de vivienda.',
   '[]',
   'Continuar suplementación preventiva. Próxima visita en 30 días.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000006',
   'bbbbbbbb-0000-0000-0000-000000000006', 'alto',
   '["palidez_severa","sin_suplementacion","sin_agua_segura","familia_extensa"]',
   'Palidez severa (0.812) en zona Norte. Sin acceso a agua potable. Familia numerosa.',
   '[{"codigo":"RM-250-2017","articulo":"Art. 8.3","texto":"Derivación inmediata para anemia severa."}]',
   'Derivar al Centro de Salud Ancash. Iniciar suplementación urgente.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000007',
   'bbbbbbbb-0000-0000-0000-000000000007', 'moderado',
   '["palidez_moderada","complementacion_irregular"]',
   'Palidez moderada con alimentación complementaria irregular.',
   '[{"codigo":"RM-250-2017","articulo":"Art. 7.1","texto":"Control en 15 días para casos moderados."}]',
   'Mejorar alimentación complementaria. Control en 15 días.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000008',
   'bbbbbbbb-0000-0000-0000-000000000008', 'bajo',
   '["palidez_normal","suplementacion_activa","dieta_variada","condiciones_optimas"]',
   'Excelente estado nutricional. Sin factores de riesgo.',
   '[]',
   'Mantener rutina. Próxima visita en 30 días.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000010',
   'bbbbbbbb-0000-0000-0000-000000000010', 'alto',
   '["palidez_severa_extrema","sin_suplementacion","parasitosis","diarrea_reciente","sin_agua_segura","familia_muy_numerosa"]',
   'Caso más severo del período (0.931). Múltiples factores de riesgo acumulados. EMERGENCIA.',
   '[{"codigo":"RM-250-2017","articulo":"Art. 8.3","texto":"Anemia severa requiere derivación inmediata."},{"codigo":"NTS-134","articulo":"§5.2","texto":"Caso de emergencia nutricional requiere notificación al equipo de salud."}]',
   'DERIVACIÓN URGENTE. Traslado inmediato al Hospital de Ancash. Notificar supervisor.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000011',
   'bbbbbbbb-0000-0000-0000-000000000011', 'moderado',
   '["palidez_moderada","suplementacion_irregular","primer_control"]',
   'Palidez moderada en bebé de 9 meses. Primer control post-natal.',
   '[{"codigo":"RM-250-2017","articulo":"Art. 7.1","texto":"Seguimiento mensual para casos moderados en menores de 12 meses."}]',
   'Iniciar suplementación regular. Control mensual obligatorio.', 'ag-model-v1.2'),

  ('dddddddd-0000-0000-0000-000000000013',
   'bbbbbbbb-0000-0000-0000-000000000013', 'bajo',
   '["palidez_normal","suplementacion_activa","buenas_condiciones"]',
   'Sin factores de riesgo identificados.',
   '[]',
   'Continuar control rutinario mensual.', 'ag-model-v1.2');

-- =============================================================================
-- DERIVACIONES (5: 3 PENDIENTES, 1 ATENDIDA, 1 CANCELADA)
-- =============================================================================
\echo '>>> Insertando derivaciones...'
INSERT INTO ia.referrals
  (id, visit_id, classification_id, referred_by_id, health_center, referral_reason, status, referred_at, attended_at)
VALUES
  ('eeeeeeee-0000-0000-0000-000000000001',
   'bbbbbbbb-0000-0000-0000-000000000001', 'dddddddd-0000-0000-0000-000000000001',
   '11111111-0000-0000-0000-000000000001',
   'Centro de Salud San Marcos',
   'Anemia severa por análisis conjuntival. Hemograma urgente requerido.',
   'PENDIENTE', '2026-06-01 14:30:00+00', NULL),

  ('eeeeeeee-0000-0000-0000-000000000002',
   'bbbbbbbb-0000-0000-0000-000000000002', 'dddddddd-0000-0000-0000-000000000002',
   '11111111-0000-0000-0000-000000000001',
   'Puesto de Salud Centro',
   'Anemia moderada con episodio diarreico.',
   'ATENDIDO', '2026-06-03 10:00:00+00', '2026-06-05 09:15:00+00'),

  ('eeeeeeee-0000-0000-0000-000000000006',
   'bbbbbbbb-0000-0000-0000-000000000006', 'dddddddd-0000-0000-0000-000000000006',
   '11111111-0000-0000-0000-000000000002',
   'Centro de Salud Ancash Norte',
   'Anemia severa. Sin suplementación. Familia en extrema pobreza.',
   'PENDIENTE', '2026-06-02 11:00:00+00', NULL),

  ('eeeeeeee-0000-0000-0000-000000000010',
   'bbbbbbbb-0000-0000-0000-000000000010', 'dddddddd-0000-0000-0000-000000000010',
   '11111111-0000-0000-0000-000000000002',
   'Hospital Regional de Ancash',
   'EMERGENCIA: anemia extrema (score 0.931). Múltiples factores de riesgo. Traslado inmediato.',
   'PENDIENTE', '2026-06-01 08:00:00+00', NULL),

  ('eeeeeeee-0000-0000-0000-000000000011',
   'bbbbbbbb-0000-0000-0000-000000000011', 'dddddddd-0000-0000-0000-000000000011',
   '11111111-0000-0000-0000-000000000001',
   'Puesto de Salud Lima Este',
   'Anemia moderada. Requiere evaluación pediátrica.',
   'CANCELADO', '2026-06-05 15:00:00+00', NULL);

-- =============================================================================
-- OUTBOX EVENTS
-- =============================================================================
\echo '>>> Insertando eventos outbox...'
INSERT INTO clinical.outbox_events (aggregate_type, aggregate_id, event_type, payload) VALUES
  ('VISIT', 'bbbbbbbb-0000-0000-0000-000000000004', 'VISIT_CREATED',
   '{"visitId":"bbbbbbbb-0000-0000-0000-000000000004","childId":"aaaaaaaa-0000-0000-0000-000000000004","status":"PENDIENTE"}'),
  ('VISIT', 'bbbbbbbb-0000-0000-0000-000000000005', 'VISIT_CREATED',
   '{"visitId":"bbbbbbbb-0000-0000-0000-000000000005","childId":"aaaaaaaa-0000-0000-0000-000000000001","status":"PENDIENTE"}'),
  ('VISIT', 'bbbbbbbb-0000-0000-0000-000000000009', 'VISIT_CREATED',
   '{"visitId":"bbbbbbbb-0000-0000-0000-000000000009","childId":"aaaaaaaa-0000-0000-0000-000000000009","status":"PENDIENTE"}');

-- =============================================================================
-- AUDIT LOG
-- =============================================================================
INSERT INTO auth.audit_logs (user_id, action, resource, ip_address) VALUES
  ('11111111-0000-0000-0000-000000000001', 'LOGIN',           'auth/login',            '192.168.1.10'),
  ('11111111-0000-0000-0000-000000000001', 'CHILD_CREATED',   'clinical/children',     '192.168.1.10'),
  ('11111111-0000-0000-0000-000000000001', 'VISIT_CREATED',   'clinical/visits',       '192.168.1.10'),
  ('11111111-0000-0000-0000-000000000001', 'IMAGE_UPLOADED',  'ia/conjunctiva-images', '192.168.1.10'),
  ('11111111-0000-0000-0000-000000000002', 'LOGIN',           'auth/login',            '192.168.1.11'),
  ('11111111-0000-0000-0000-000000000002', 'CHILD_CREATED',   'clinical/children',     '192.168.1.11'),
  ('22222222-0000-0000-0000-000000000001', 'LOGIN',           'auth/login',            '192.168.1.20'),
  ('22222222-0000-0000-0000-000000000001', 'REFERRAL_READ',   'ia/referrals',          '192.168.1.20'),
  ('22222222-0000-0000-0000-000000000001', 'REFERRAL_UPDATE', 'ia/referrals/eeeeeeee-0000-0000-0000-000000000002', '192.168.1.20'),
  ('33333333-0000-0000-0000-000000000001', 'LOGIN',           'auth/login',            '192.168.1.30'),
  ('33333333-0000-0000-0000-000000000001', 'DASHBOARD_VIEW',  'supervisor/dashboard',  '192.168.1.30'),
  ('00000000-0000-0000-0000-000000000001', 'LOGIN',           'auth/login',            '192.168.1.100'),
  ('00000000-0000-0000-0000-000000000001', 'ADMIN_ACCESS',    'admin/users',           '192.168.1.100');

\echo '>>> Seed v3 completado.'
\echo ''
SELECT 'Usuarios'           AS tabla, COUNT(*) AS total FROM auth.users
UNION ALL SELECT 'Niños',             COUNT(*) FROM clinical.children
UNION ALL SELECT 'Visitas',           COUNT(*) FROM clinical.visits
UNION ALL SELECT 'Imágenes IA',       COUNT(*) FROM ia.conjunctiva_images
UNION ALL SELECT 'Clasificaciones',   COUNT(*) FROM ia.risk_classifications
UNION ALL SELECT 'Derivaciones',      COUNT(*) FROM ia.referrals
UNION ALL SELECT '  PENDIENTES',      COUNT(*) FROM ia.referrals WHERE status = 'PENDIENTE'
UNION ALL SELECT '  ATENDIDAS',       COUNT(*) FROM ia.referrals WHERE status = 'ATENDIDO'
UNION ALL SELECT '  CANCELADAS',      COUNT(*) FROM ia.referrals WHERE status = 'CANCELADO'
UNION ALL SELECT 'Outbox pendientes', COUNT(*) FROM clinical.outbox_events WHERE published_at IS NULL;
