CREATE TABLE IF NOT EXISTS productos (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    precio NUMERIC(10,2) NOT NULL CHECK (precio >= 0),
    stock INTEGER NOT NULL DEFAULT 0 CHECK (stock >= 0)
);

CREATE TABLE IF NOT EXISTS servicios (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    precio NUMERIC(10,2) NOT NULL CHECK (precio >= 0)
);

-- Extension aditiva del catalogo (Guia 20).
ALTER TABLE public.productos
  ADD COLUMN IF NOT EXISTS codigo TEXT,
  ADD COLUMN IF NOT EXISTS categoria TEXT,
  ADD COLUMN IF NOT EXISTS principio_activo TEXT,
  ADD COLUMN IF NOT EXISTS presentacion TEXT,
  ADD COLUMN IF NOT EXISTS especie TEXT;
CREATE UNIQUE INDEX IF NOT EXISTS idx_productos_codigo ON public.productos(codigo);
ALTER TABLE public.servicios
  ADD COLUMN IF NOT EXISTS codigo TEXT,
  ADD COLUMN IF NOT EXISTS categoria TEXT,
  ADD COLUMN IF NOT EXISTS especie TEXT,
  ADD COLUMN IF NOT EXISTS duracion TEXT,
  ADD COLUMN IF NOT EXISTS observaciones TEXT;
CREATE UNIQUE INDEX IF NOT EXISTS idx_servicios_codigo ON public.servicios(codigo);
