-- =============================================================================
-- V7 - Sistema de 4 roles: SUPERADMIN, ADMIN, MANAGER, USER
--      Renombra ROLE_SUPER_ADMIN → ROLE_SUPERADMIN
--      Agrega ROLE_MANAGER con permiso PERSON_MANAGE
-- =============================================================================

-- Renombrar ROLE_SUPER_ADMIN → ROLE_SUPERADMIN (sin guión)
UPDATE auth_schema.roles
SET name        = 'ROLE_SUPERADMIN',
    description = 'Propietario del sistema — acceso total, gestiona roles de administrador'
WHERE name = 'ROLE_SUPER_ADMIN';

-- Nuevo permiso: gestión de personas
INSERT INTO auth_schema.permissions (name, description) VALUES
    ('PERSON_MANAGE', 'Crear, actualizar y vincular registros de personas');

-- Nuevo rol: MANAGER
INSERT INTO auth_schema.roles (name, description) VALUES
    ('ROLE_MANAGER', 'Usuario con poder para gestionar datos de personas y del sistema');

-- Permisos de ROLE_MANAGER
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'ROLE_MANAGER'
  AND p.name IN ('USER_READ', 'PERSON_MANAGE');

-- ROLE_SUPERADMIN hereda todos los permisos incluyendo el nuevo
INSERT INTO auth_schema.role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM auth_schema.roles r, auth_schema.permissions p
WHERE r.name = 'ROLE_SUPERADMIN'
  AND p.name = 'PERSON_MANAGE'
  AND NOT EXISTS (
      SELECT 1 FROM auth_schema.role_permissions rp2
      WHERE rp2.role_id = r.id AND rp2.permission_id = p.id
  );
