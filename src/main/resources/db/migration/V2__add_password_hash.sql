-- =============================================================
--  V2__add_password_hash.sql
--  Agrega password_hash a usuarios para auth Spring Boot.
--  NOTA: el hash del admin se establece via /setup al arrancar.
-- =============================================================

ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);

-- Usuario admin base (sin password — se establece via /setup)
INSERT INTO usuarios (
    id_usuario, nombre, apellido, correo,
    numero_documento, id_rol, activo, estado_usuario,
    created_at, updated_at
)
VALUES (
    gen_random_uuid(),
    'Administrador', 'DrivePro',
    'admin@gmail.com',
    '00000000', 1, true, 'activo',
    NOW(), NOW()
)
ON CONFLICT (correo) DO NOTHING;

COMMENT ON COLUMN usuarios.password_hash IS
    'Contraseña BCrypt gestionada por Spring Boot Security.';
