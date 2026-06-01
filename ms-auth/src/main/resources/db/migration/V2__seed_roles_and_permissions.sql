-- =============================================================================
-- V2 - Datos iniciales: roles y permisos base del sistema
-- =============================================================================

-- Permisos granulares
INSERT INTO auth_schema.permissions (name, description) VALUES
    ('USER_READ',         'Leer información de usuarios'),
    ('USER_WRITE',        'Crear y actualizar usuarios'),
    ('USER_DELETE',       'Eliminar usuarios (soft delete)'),
    ('ROLE_ASSIGN',       'Asignar roles a usuarios'),
    ('ROLE_MANAGE',       'Crear y modificar roles'),
    ('AUDIT_READ',        'Leer el log de auditoría'),
    ('SYSTEM_CONFIG',     'Configurar parámetros del sistema'),
    ('OAUTH_MANAGE',      'Gestionar cuentas OAuth vinculadas');

-- Roles base
INSERT INTO auth_schema.roles (name, description) VALUES
    ('ROLE_USER',         'Usuario estándar del sistema'),
    ('ROLE_ADMIN',        'Administrador con acceso a gestión de usuarios'),
    ('ROLE_SUPER_ADMIN',  'Administrador con acceso total al sistema');

-- Permisos del ROLE_USER
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'ROLE_USER'
  AND p.name IN ('USER_READ');

-- Permisos del ROLE_ADMIN
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'ROLE_ADMIN'
  AND p.name IN ('USER_READ', 'USER_WRITE', 'USER_DELETE', 'ROLE_ASSIGN', 'AUDIT_READ', 'OAUTH_MANAGE');

-- Permisos del ROLE_SUPER_ADMIN (todos)
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'ROLE_SUPER_ADMIN';
