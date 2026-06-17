-- =============================================================
--  V3__add_licencias_texto.sql
--  Agrega columna licencias_texto a usuarios.
--  Hibernate no mapea bien arrays de enums nativos de PostgreSQL,
--  por lo que usamos un campo VARCHAR con valores separados por coma.
-- =============================================================

ALTER TABLE usuarios
    ADD COLUMN IF NOT EXISTS licencias_texto VARCHAR(50);

-- Migrar valores existentes del array al texto
UPDATE usuarios
SET licencias_texto = array_to_string(licencias::text[], ',')
WHERE licencias IS NOT NULL AND array_length(licencias, 1) > 0;

COMMENT ON COLUMN usuarios.licencias_texto IS
    'Licencias del instructor separadas por coma. Ej: A-I,A-IIa';
