# EFT — vistas públicas y Contacto, segundo bloque

Validado inicialmente el 15-12-2026 (America/Santiago), con verificaciones adicionales el 16-12-2026. Cambios en la copia aislada, rama local `review/vistas-publicas-eft`. **Sin push, despliegue ni SQL en AWS/RDS.**

Este bloque contiene también el incremento anterior de mascotas/citas. El registro histórico de ese incremento está en EFT_MASCOTAS_CITAS.md; los resultados vigentes de este paquete son los de este documento.

## Versiones contrastadas con GitHub

- Frontend: ervin-millanguir/veterinaria_Happy_Pawss_fronten, main = 6dec9f7fc7c10f56e028792cd4cb4e2a98405221.
- Backend: ervin-millanguir/veterinaria_Happy_Pawss_backend, main = 955bc68f5481b8eb9cb69a6a4d73cbf611ec0d84.
- La comparación final mediante GitHub indicó `identical` para ambas bases y sus ramas main.
- Se conservaron las copias anteriores de trabajo y se preparó este bloque en worktrees separados. No se sobrescribió la carpeta SSH del usuario.

## Funciones nuevas

- Inicio público en `/`, compatible con `/inicio`; mantiene los resúmenes privados únicamente al existir sesión válida de dueño.
- Catálogo, detalle, categorías y mapa públicos. El proveedor de productos consulta la API también sin sesión. Las mutaciones del catálogo conservan autorización ADMIN en el servidor.
- `/nosotros`, `/contacto`, `/blog` y dos detalles `/blog/:slug`, con navegación de cabecera y pie de página.
- Artículos editoriales originales sobre cómo organizar visitas y consultar historial/avisos en la plataforma. No son registros ficticios del negocio ni recomendaciones clínicas.
- Contacto con validación separada de la UI, campos accesibles, indicador de envío y conservación del texto ante fallos. Sólo muestra confirmación tras respuesta de persistencia de la API.
- POST `/api/v1/contactos` y alias `/api/contactos`: validación en servidor y guardado real en la base principal. La respuesta pública devuelve ID y fecha, no correo ni mensaje.
- GET de esos endpoints: exclusivo ADMIN, paginado en grupos de 20. `/admin/contactos` permite consultar los mensajes; dueños y recepción no acceden.
- Límite independiente de cinco envíos de contacto por minuto por dirección del cliente directo. Está en memoria por proceso, expira y tiene un máximo de direcciones almacenadas; no se presenta como limitación distribuida entre instancias.
- Se corrigieron mensajes de listas vacías que aparecían al cargar o fallar el catálogo. Los errores de detalle tienen role=alert.
- El mapa conserva ubicación referencial de Rancagua, sin inventar una dirección. Si se configuran dirección y coordenadas válidas, muestra la dirección configurada.
- Conserva diseño, fotografías, temas y funciones del primer bloque.

## Archivos principales

Frontend: App.jsx; Navbar/Footer; ProductosProvider; Inicio/Servicios/Productos/Categorias y detalles; Nosotros; Contacto; Blog; AdminContactos; contactoService; utils/contacto; artículos; estilos; pruebas; ejecutor E2E.

Backend: SecurityConfig (GET públicos específicos, POST de contacto y límite separado); ContactsController; ContactRateLimiter; contactos_eft.sql; OpenAPI; pruebas Java y contratos; ejecutor aislado. El paquete incluye además los archivos del primer bloque.

## Comprobaciones ejecutadas

| Verificación | Resultado |
|---|---|
| Vitest frontend | 73/73, 20 archivos |
| Maven API principal | 12/12 pruebas Java; package correcto |
| Maven clínica | 4/4 pruebas Java; package correcto |
| Contratos REST existentes actualizados | 36/36 contra Spring real |
| API/migración/persistencia | 62 comprobaciones aprobadas, dos servicios y PostgreSQL 16.2 reales |
| Chromium, React, Axios, Spring y PostgreSQL | 17 comprobaciones aprobadas |
| Vite build | Correcto; advertencia por bundle de más de 500 kB |
| Lint (ejecución del 15-12) | Sin errores, 11 advertencias; incluye una advertencia de actualización de estado en efecto en AdminContactos |

La ejecución E2E cubre inicio y catálogo públicos con datos reales, ambos artículos, validación/envío de Contacto y lectura administrativa, protección de mensajes frente a visitante, registro de mascota, solicitud de cita, comprobante recuperable, confirmación/reagenda y aislamiento por cuenta. También comprueba seis vistas públicas (inicio, Nosotros, Contacto, Blog, productos, servicios) y Mis mascotas a 360, 768 y 1280 px, sin desbordamiento horizontal. Eso no sustituye una auditoría visual completa de cada pantalla.

La API prueba permisos 401/403, la validación de Contacto, persistencia y privacidad de su respuesta, límite 429, catálogo público sin apertura de mutaciones, conflictos 409 de citas, datos clínicos protegidos, caída de clínica y conservación de mascotas/citas/contactos al reiniciar realmente ambos procesos. Se probaron las migraciones de mascotas y contactos dos veces en una base nueva aislada; no se probó la migración sobre una copia completa de RDS.

Los roles del entorno de pruebas se preparan con cuentas ficticias, mediante la API y ajustes en la base temporal exclusivamente como fixture. No se editaron manualmente datos del negocio para completar el flujo de interfaz.

### Cobertura global frontend

Incluye todos los archivos JS/JSX de src, incluso los no importados por tests:

- Sentencias 43,35 % (473/1091).
- Ramas 41,75 % (410/982).
- Funciones 36,99 % (138/373).
- Líneas 49,87 % (384/770).

Son resultados de esta versión; no se suman pruebas históricas ni ejecuciones repetidas. No se ejecutaron la suite clínica Docker histórica ni Express. No se afirma cobertura completa ni cumplimiento total del EFT.

### Verificaciones posteriores de dependencias y navegador (16-12-2026)

Estas ejecuciones se hicieron después de actualizar React Router y Swagger, y no deben confundirse con las pruebas integrales anteriores:

| Verificación posterior | Resultado |
|---|---|
| `npm audit --json` frontend | Código 0; 0 vulnerabilidades |
| `npm ls react-router-dom react-router` | Código 0; árbol válido, React Router 7.18.7 |
| Vitest frontend | 77/77 pruebas aprobadas |
| `npm run build` frontend | Correcto; mantiene la advertencia existente de bundle superior a 500 kB |
| `npm audit --json` backend Node | Código 0; 0 vulnerabilidades |
| `npm ls swagger-jsdoc glob` | Código 0; árbol válido, `swagger-jsdoc` 6.3.0 y override intencional de `glob` 14.0.6 |
| Contratos REST backend Node | 35/35 pruebas aprobadas con base temporal aislada |
| Prueba headless reciente en Chromium | `/login` cargó con HTTP 200; navegación a `/registro`; mostrar/ocultar contraseña en acceso y ambos campos de registro; 0 errores JavaScript |

La prueba reciente de navegador fue un smoke test de rutas y visibilidad de campos: no envió credenciales ni completó autenticación o registro. Los flujos integrales de mascotas, citas, comprobantes, contacto, permisos, reagendamiento y persistencia corresponden a las ejecuciones anteriores descritas arriba; no se volvieron a ejecutar en este smoke test tras la actualización de React Router. La validación REST y las auditorías posteriores sí se ejecutaron nuevamente tras actualizar las dependencias de Node.

## Repetir en aislamiento

1. Frontend: npm ci; npm test; npm run build. Cobertura: `npm run test:coverage -- --coverage.include='src/**/*.{js,jsx}'`.
2. Compilar los módulos backend/springboot y backend/clinica con `mvn -B package` (JDK completo compatible con objetivo Java 21).
3. Para contratos, instalar dependencias de backend/nodejs con npm ci; esas bibliotecas se usan sólo para pruebas, no para arrancar Express.
4. Desde la raíz backend, ejecutar `python scripts/verify-mascotas-citas.py --pg-bin /ruta/postgresql/bin --skip-build --contract --frontend /ruta/frontend`.
5. Playwright debe estar disponible en el entorno, mediante el módulo instalado o HAPPY_PLAYWRIGHT_MODULE; HAPPY_CHROMIUM indica el ejecutable Chromium.

El ejecutor genera un clúster PostgreSQL nuevo y dos bases temporales, sólo en loopback. Usa autenticación trust únicamente en ese clúster efímero, nunca en RDS. No lee .env ni usa bases existentes. Detiene los servicios y elimina únicamente sus propios archivos temporales. La implementación conserva el nombre del ejecutor anterior, ahora ampliado a las vistas públicas.

## Aplicación posterior

- Este paquete es acumulativo respecto de las dos bases GitHub, no un parche para aplicar encima del ZIP anterior. Si ya se aplicó el anterior, comparar los archivos antes de integrar o usar los parches incrementales incluidos.
- En una futura actualización acordada, revisar/respaldar la base principal y probar primero las migraciones `mascota_cita_eft.sql` y `contactos_eft.sql`. Ambas van en la base principal; no en la clínica.
- La tabla contactos almacena datos enviados por visitantes y sólo puede consultarse desde API con rol ADMIN. No debe exponerse directamente desde PostgreSQL.
- Conservar secretos del entorno. HP_CLINIC_URL debe señalar la clínica y CLINIC_IDENTITY_URL el servicio principal. Frontend y servicios deben actualizarse coordinadamente por el contrato de mascotaId del primer bloque.
- No se ejecutó ninguna de esas acciones sobre producción. La web de AWS sigue con su versión anterior.

## Entorno manual aislado

- En VS Code, reenvía únicamente el puerto `15173` y abre `http://localhost:15173/`.
- El frontend escucha en `127.0.0.1:15173`; las API principal y clínica usan `127.0.0.1:18083` y `127.0.0.1:18084`. No se publican en interfaces externas.
- Para detener sólo las aplicaciones y conservar los datos, identifica primero los PID vigentes con `ss -ltnp | grep -E ':(15173|18083|18084)\b'` y termina únicamente los PID verificados de esos puertos. No borres ni detengas el almacenamiento PostgreSQL si se deben conservar los datos.
- Este acceso corresponde al entorno aislado de revisión; no es la web publicada ni usa producción.

## Pendientes del EFT

CRUD independiente de categorías; disponibilidad crítica de atención; historial administrativo por usuario; reportes de pacientes nuevos; confirmar ubicación; ampliar cobertura; cerrar ERS, manual, evidencias, ZIP completos y video. Contacto no envía correos ni permite responder desde el panel; registrar y consultar mensajes es el alcance implementado.
