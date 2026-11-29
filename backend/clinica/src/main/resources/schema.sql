CREATE TABLE IF NOT EXISTS mascotas (
 id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 dueno_id INTEGER NOT NULL CHECK (dueno_id > 0),
 nombre VARCHAR(100) NOT NULL,
 especie VARCHAR(30) NOT NULL,
 raza VARCHAR(100) NOT NULL DEFAULT '',
 creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS mascotas_dueno_idx ON mascotas(dueno_id);
CREATE TABLE IF NOT EXISTS consultas (
 id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 mascota_id INTEGER NOT NULL REFERENCES mascotas(id),
 autor_id INTEGER NOT NULL CHECK (autor_id > 0),
 fecha DATE NOT NULL,
 diagnostico VARCHAR(2000) NOT NULL,
 medicamentos VARCHAR(2000) NOT NULL DEFAULT '',
 vacuna VARCHAR(200) NOT NULL DEFAULT '',
 proxima_vacuna DATE,
 creado_en TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK (proxima_vacuna IS NULL OR (vacuna <> '' AND proxima_vacuna >= fecha))
);
CREATE INDEX IF NOT EXISTS consultas_mascota_idx ON consultas(mascota_id,fecha);
