-- Aplicar primero en una base aislada, antes de arrancar la API nueva.
-- No atribuye automáticamente las citas históricas a mascotas por nombre.
BEGIN;
ALTER TABLE citas ADD COLUMN IF NOT EXISTS mascota_id INTEGER;
ALTER TABLE citas DROP CONSTRAINT IF EXISTS citas_mascota_id_positivo;
ALTER TABLE citas ADD CONSTRAINT citas_mascota_id_positivo CHECK (mascota_id IS NULL OR mascota_id > 0);
CREATE INDEX IF NOT EXISTS idx_citas_mascota ON citas(mascota_id);
-- Referencia lógica: mascotas vive en la base del servicio clínico.
ALTER TABLE citas DROP CONSTRAINT IF EXISTS citas_especie_check;
ALTER TABLE citas ADD CONSTRAINT citas_especie_check
    CHECK (especie IN ('Perro', 'Gato', 'Ave', 'Conejo', 'Otro'));
COMMIT;
