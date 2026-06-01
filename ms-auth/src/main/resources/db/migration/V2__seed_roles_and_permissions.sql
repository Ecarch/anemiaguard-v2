-- =============================================================================
-- V2 - Roles y permisos AnemiaguardV2
-- =============================================================================

-- Permisos granulares
INSERT INTO auth_schema.permissions (name, description) VALUES
    ('USER_READ',        'Ver lista de usuarios'),
    ('USER_WRITE',       'Crear y editar usuarios'),
    ('USER_DELETE',      'Eliminar usuarios (soft delete)'),
    ('USER_APPROVE',     'Aprobar/rechazar solicitudes de acceso'),
    ('ROLE_ASSIGN',      'Asignar roles a usuarios'),
    ('CHILD_READ',       'Consultar niños y visitas'),
    ('CHILD_WRITE',      'Registrar niños y visitas de campo'),
    ('IA_READ',          'Ver resultados de análisis IA'),
    ('REFERRAL_READ',    'Ver derivaciones'),
    ('REFERRAL_WRITE',   'Atender y gestionar derivaciones'),
    ('REPORT_READ',      'Ver reportes por zona'),
    ('AUDIT_READ',       'Ver logs de auditoría'),
    ('OAUTH_MANAGE',     'Gestionar cuentas OAuth vinculadas');

-- Roles AnemiaguardV2
INSERT INTO auth_schema.roles (name, description) VALUES
    ('ADMIN',      'Administrador — acceso total'),
    ('SUPERVISOR', 'Supervisor DESCO — supervisión y reportes'),
    ('PROMOTOR',   'Promotor Comunitario — registro de campo'),
    ('MEDICO',     'Personal de Salud — atención de derivaciones'),
    ('READONLY',   'Auditor / Consultor — solo lectura');

-- ADMIN: todos los permisos
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'ADMIN';

-- SUPERVISOR: ver + reportes + auditoría (no gestión de usuarios)
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'SUPERVISOR'
  AND p.name IN ('CHILD_READ', 'IA_READ', 'REFERRAL_READ', 'REPORT_READ', 'AUDIT_READ');

-- PROMOTOR: registro de campo
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'PROMOTOR'
  AND p.name IN ('CHILD_READ', 'CHILD_WRITE', 'IA_READ');

-- MEDICO: atención clínica
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'MEDICO'
  AND p.name IN ('CHILD_READ', 'IA_READ', 'REFERRAL_READ', 'REFERRAL_WRITE');

-- READONLY: solo consulta
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'READONLY'
  AND p.name IN ('CHILD_READ', 'IA_READ', 'REFERRAL_READ', 'REPORT_READ');
