-- Base principal. Revisar y probar antes de aplicar en un entorno con datos.
-- No elimina ni modifica usuarios, mascotas ni citas.
CREATE TABLE IF NOT EXISTS contactos (
 id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 nombre VARCHAR(120) NOT NULL CHECK (length(trim(nombre)) BETWEEN 2 AND 120),
 correo VARCHAR(254) NOT NULL,
 mensaje VARCHAR(2000) NOT NULL CHECK (length(trim(mensaje)) BETWEEN 10 AND 2000),
 creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS contactos_fecha_idx ON contactos(creado_en DESC,id DESC);
