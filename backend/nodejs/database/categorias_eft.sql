-- Base PRINCIPAL, después de schema.sql. Ejecutar como propietario de las tablas.
-- Migración aditiva y repetible: conserva IDs, catálogo, citas y texto histórico.
BEGIN;
CREATE TABLE IF NOT EXISTS categorias (
 id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 nombre TEXT NOT NULL CHECK (length(btrim(nombre)) BETWEEN 1 AND 100),
 tipo TEXT NOT NULL CHECK (tipo IN ('productos','servicios')),
 UNIQUE (id,tipo)
);
CREATE UNIQUE INDEX IF NOT EXISTS categorias_nombre_tipo ON categorias(tipo,lower(translate(btrim(nombre),'ÁÉÍÓÚÜÑ','áéíóúüñ')));
ALTER TABLE productos ADD COLUMN IF NOT EXISTS categoria_id INTEGER REFERENCES categorias(id) ON DELETE RESTRICT;
ALTER TABLE servicios ADD COLUMN IF NOT EXISTS categoria_id INTEGER REFERENCES categorias(id) ON DELETE RESTRICT;
-- No se truncan nombres históricos; un dato incompatible provoca rollback para revisarlo.
INSERT INTO categorias(nombre,tipo)
 SELECT min(btrim(categoria)), 'productos' FROM productos
 WHERE nullif(btrim(categoria),'') IS NOT NULL GROUP BY lower(translate(btrim(categoria),'ÁÉÍÓÚÜÑ','áéíóúüñ'))
 ON CONFLICT DO NOTHING;
INSERT INTO categorias(nombre,tipo)
 SELECT min(btrim(categoria)), 'servicios' FROM servicios
 WHERE nullif(btrim(categoria),'') IS NOT NULL GROUP BY lower(translate(btrim(categoria),'ÁÉÍÓÚÜÑ','áéíóúüñ'))
 ON CONFLICT DO NOTHING;
UPDATE productos p SET categoria_id=c.id,categoria=c.nombre FROM categorias c
 WHERE p.categoria_id IS NULL AND c.tipo='productos' AND lower(translate(btrim(p.categoria),'ÁÉÍÓÚÜÑ','áéíóúüñ'))=lower(translate(btrim(c.nombre),'ÁÉÍÓÚÜÑ','áéíóúüñ'));
UPDATE servicios s SET categoria_id=c.id,categoria=c.nombre FROM categorias c
 WHERE s.categoria_id IS NULL AND c.tipo='servicios' AND lower(translate(btrim(s.categoria),'ÁÉÍÓÚÜÑ','áéíóúüñ'))=lower(translate(btrim(c.nombre),'ÁÉÍÓÚÜÑ','áéíóúüñ'));
COMMIT;
