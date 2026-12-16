# Categorías EFT — implementación y aplicación

Base frontend: 135f10fccd13ff968502eee385e3682eccee3c44.
Base backend: 348d2936c180a644ada541d2614674f560320bcc.

## Comportamiento

El administrador puede crear, consultar, renombrar y eliminar categorías de productos o servicios en `/admin/categorias`. La consulta GET es pública; POST/PUT/DELETE requieren ADMIN. Dueño y recepción reciben 403. Un nombre no se repite para el mismo tipo, ignorando mayúsculas y espacios exteriores; el tipo se conserva al editar. Una categoría con elementos asociados devuelve 409 al eliminarse. Primero se deben reasignar o eliminar sus elementos.

Los formularios de producto y servicio consultan las categorías de la API y envían `categoriaId`. El servidor comprueba existencia y tipo; `categoriaId: null` permite desasociar por API. Las respuestas mantienen `categoria` como nombre y añaden `categoriaId`. El nombre de una categoría existente sigue aceptándose para clientes anteriores; los nombres desconocidos requieren crear primero una categoría. Se permite catálogo sin categoría para conservar los registros y contratos antiguos.

Renombrar actualiza el nombre de los elementos asociados dentro de una transacción; se conserva su identificador. La vista pública de categorías de servicios incluye las categorías creadas aunque todavía no tengan servicios. Los filtros del catálogo muestran las categorías de sus elementos. El panel refresca el estado local y el contexto de productos sin recargar manualmente la página. Otras sesiones deben volver a consultar sus datos; no se implementa sincronización en tiempo real.

## Migración

En la base PRINCIPAL, después de `schema.sql`, del catálogo inicial y de las migraciones previas, aplicar `backend/nodejs/database/categorias_eft.sql` como propietario. Crea categorías y claves externas, agrupa los nombres existentes por tipo y vincula el catálogo por ID sin modificar IDs de productos, servicios ni citas. Es repetible. Un nombre histórico superior a 100 caracteres impide aplicar la migración y permite revisarlo; no se trunca silenciosamente.

Conservar un respaldo verificado antes de aplicarla. No ejecutar contra la base clínica. Si la aplicación usa un rol distinto del propietario, otorgarle SELECT/INSERT/UPDATE/DELETE sobre `categorias` y USAGE/SELECT sobre `categorias_id_seq`, además de los permisos existentes sobre productos y servicios. Sustituir el rol por el real, sin conceder privilegios a PUBLIC. No incluir contraseñas en comandos publicados.

El backend nuevo necesita la migración antes de arrancar. Actualizar API principal y frontend coordinadamente. La API clínica no cambia. Mantener las rutas reales Nginx y las credenciales actuales. Respaldar artefactos y configuración para restaurar la versión anterior si falla la comprobación. La migración aditiva puede permanecer al volver a la versión anterior; no borrar la tabla ni sus asociaciones como procedimiento automático de rollback.

## Repetir las pruebas

Frontend: `npm ci`, `npm test`, `npm run build`, `npm run lint`.
Cobertura global: `npm run test:coverage -- --coverage.include='src/**/*.{js,jsx}'`.
Backend: `mvn -B package` en `backend/springboot` y `backend/clinica`, con JDK completo compatible con Java 21.
Integración: `python3 scripts/verify-mascotas-citas.py --pg-bin /ruta/postgresql/bin --skip-build --contract --frontend /ruta/frontend`.
El ejecutor requiere las dependencias de `backend/nodejs`, Playwright y Chromium; crea bases efímeras en loopback y nunca utiliza RDS ni archivos .env. `HAPPY_PLAYWRIGHT_MODULE` y `HAPPY_CHROMIUM` permiten indicar las herramientas del entorno.

## Recorrido para grabar

1. Administrador abre Categorías, crea una categoría de Servicios.
2. En Servicios crea un servicio y selecciona esa categoría.
3. En Categorías renombra la categoría; consulta el catálogo público y filtra por el nombre actualizado.
4. Intenta eliminar la categoría asociada: el sistema muestra un conflicto 409 comprensible.
5. Reasigna o elimina el servicio y elimina la categoría vacía.
6. Muestra que recepción no puede ingresar a `/admin/categorias` y que el catálogo sigue siendo público.
7. Repite la asignación con una categoría de Productos.

Esta entrega resuelve categorías; no completa disponibilidad crítica, historial administrativo por usuario, tratamientos/próximo control ni reportes de pacientes nuevos. Los cambios se validan en aislamiento; su aplicación posterior a AWS debe comprobarse desde la URL pública.

## Resultado comprobado el 16-12-2026

| Comprobación | Resultado |
|---|---:|
| Vitest | 84/84, 22 archivos |
| Compilación Vite | Aprobada; advertencia de bundle >500 kB |
| Lint | 0 errores; 11 advertencias preexistentes |
| Maven API principal | 12/12 |
| Maven clínica (regresión) | 4/4 |
| PostgreSQL y API reales, incluyendo migración repetible | 93/93 |
| Contratos REST principales sobre Spring | 36/36 |
| Chromium con React/Axios y PostgreSQL reales | 21/21 |
| Cobertura global V8: líneas | 52,41 % (423/807) |

Chromium verificó crear categoría, asociar servicio desde su formulario, renombrar y filtrar públicamente, rechazar eliminación con elementos, eliminar después y denegar el CRUD a recepción. La integración API verificó también asociación y renombrado de productos. Las comprobaciones de tamaños 360, 768 y 1280 corresponden a seis vistas públicas y Mis mascotas; no constituyen una auditoría completa del panel de categorías. No se ejecutaron estas pruebas contra AWS/RDS. La compilación usó JDK 25 con objetivo Java 21; las pruebas de integración ejecutaron los JAR en Java 21.
