# EFT: mascotas y citas — primer incremento

> Registro del primer bloque. Para el paquete acumulativo vigente, consultar [EFT público y Contacto](EFT_PUBLICO_CONTACTO.md).

Validado el 15-12-2026 (America/Santiago). Cambios en rama local `fix/mascotas-citas-eft`; no publicados ni desplegados.

## Bases revisadas

- Frontend `6dec9f7fc7c10f56e028792cd4cb4e2a98405221`.
- Backend `955bc68f5481b8eb9cb69a6a4d73cbf611ec0d84`.
- Ramas remotas `main` consultadas nuevamente al terminar: conservan esos commits.
- No había cambios previos ni AGENTS.md aplicables en las copias de trabajo.

## Comportamiento

El dueño registra nombre, especie y raza opcional desde **Mis mascotas**. La API deriva el dueño de la sesión JWT y rechaza campos de atribución o datos clínicos. El registro privilegiado de fichas se conserva para administración/recepción.

El formulario de cita consulta las mascotas del usuario y permite seleccionar una. Envía `mascotaId`, `servicioId`, fecha, hora y motivo. La API principal verifica la mascota mediante REST con el servicio clínico usando el JWT del dueño, comprueba la propiedad y obtiene su nombre/especie del servidor. No confía en el nombre, especie ni dueño enviados por el navegador. Si clínica falla, no inserta una cita sin verificar y devuelve 503.

La cita conserva `mascota_id` y una copia de nombre/especie. Las citas anteriores conservan todos sus datos y `mascota_id=NULL`; no se enlazan por coincidencia de nombre. El comprobante tiene ID, fecha de solicitud, datos de cita y estado actual; se puede abrir otra vez desde **Mis citas** y al recargar.

Se conserva la prohibición de que los dueños escriban diagnósticos/vacunas o consulten mascotas ajenas. Recepción confirma/reagenda, pero no administra usuarios.

## Evidencia realmente ejecutada

| Comprobación | Resultado |
|---|---|
| Frontend inicial antes de editar | 46/46 Vitest; build correcto |
| Frontend final | 58/58 Vitest, 18 archivos |
| Compilación Vite | Correcta; conserva advertencia de bundle >500 kB |
| Lint | Sin errores; 10 advertencias preexistentes, sin cambios en esa lógica |
| Java API principal | 10/10 (5 existentes + 5 del cliente de mascotas) |
| Java servicio clínico | 4/4 nuevas pruebas de registro propio y permisos |
| Contrato REST principal actualizado para mascota registrada | 36/36 con Spring y PostgreSQL reales |
| Dos servicios Spring reales + PostgreSQL 16.2 | 41/41 comprobaciones de API/migración |
| Chromium, React, Axios, Spring y PostgreSQL reales | 10/10 comprobaciones de interfaz |
| Adaptación nueva pantalla Mis mascotas | Sin desbordamiento a 360, 768 y 1280 px |

Las 41 comprobaciones incluyen migración aplicada dos veces, conservación de una cita anterior, registro e ingreso de cuentas ficticias, propiedad de mascotas, rechazo de horarios ocupados (409) sin inserción duplicada, recepción sin permisos de usuarios (403), ficha clínica protegida, historial y aviso de vacunación, error 503 con clínica caída y persistencia al reiniciar realmente ambos servicios.

Las 10 comprobaciones de interfaz incluyen registro de mascota, selección y reserva, comprobante al recargar, confirmación/reagenda desde recepción, cambio visto por el dueño, recuperación del comprobante desde historial, aislamiento entre dueños, restricción de recepción, entrada al panel de administrador y tres tamaños de pantalla. Las cuentas de cada rol se preparan por API en almacenamiento aislado; la elevación de roles se usa sólo como preparación del test, no como paso del flujo de negocio.

### Cobertura Vitest completa del frontend

Se incluyeron **todos** los archivos `src/**/*.js` y `src/**/*.jsx`, incluso los no importados por las pruebas. No representa cobertura E2E ni del backend.

- Sentencias: 36,98 % (375/1014).
- Ramas: 33,73 % (308/913).
- Funciones: 32,36 % (112/346).
- Líneas: 41,92 % (301/718).

No se declara terminado el EFT ni cobertura completa. La suite REST principal de 36 casos fue adaptada al contrato con `mascotaId` y ejecutada nuevamente contra los servicios reales y la base temporal: 36/36. Las ejecuciones históricas de esa suite no se cuentan otra vez. Las 21 pruebas clínicas históricas en Docker y la suite Express no se ejecutaron en esta revisión. Las pruebas nuevas usan el contrato real actualizado y se entregan en los scripts indicados.

## Trazabilidad del incremento

| Requisito | Implementación | Evidencia |
|---|---|---|
| Dueño registra mascota propia | MisMascotas, FormularioMascota; POST clínica/mis-mascotas | Vitest, OwnerPetTest, API y navegador |
| Seleccionar mascota para reservar | FormularioSolicitudCita; OwnedPetClient; AppointmentService | Vitest, OwnedPetClientTest, API y navegador |
| Restricción de datos clínicos y titularidad | ClinicalController; Identity; JWT y permisos existentes | Pruebas Java, rechazo 403/404 y segunda cuenta |
| Evitar cita duplicada en horario ocupado | Índice único activo existente en PostgreSQL | HTTP 409 y conteo sin duplicados |
| Confirmación y reagendamiento | Agenda existente y comprobante actualizado | Navegador recepción → dueño y consulta API |
| Comprobante recuperable | CitaResultado; ListaMisCitas | Recarga, enlace del historial y segunda cuenta |
| Conservación de datos | Migración SQL y PostgreSQL separado por servicio | Cita histórica conservada; reinicio de procesos |

## Ejecución reproducible aislada

Entorno validado: Linux, Node 24, PostgreSQL 16.2 y procesos Spring ejecutados con Java 21. La compilación utilizó un JDK completo 25 con objetivo Java 21; los proyectos conservan `java.version=21`. También se puede compilar con un JDK 21 completo.

1. En frontend: `npm ci`, `npm test`, `npm run build`.
2. Cobertura: `npm run test:coverage -- --coverage.include='src/**/*.{js,jsx}'`.
3. En cada módulo `backend/springboot` y `backend/clinica`: `mvn -B package`.
4. Desde la raíz del backend: `python scripts/verify-mascotas-citas.py --pg-bin /ruta/postgresql/bin --skip-build`.
5. Para repetir también los 36 contratos REST: instalar las dependencias de `backend/nodejs` con `npm ci` y añadir `--contract` al runner aislado. Sólo se usan sus bibliotecas de pruebas; el servidor sigue siendo Spring. El verificador anterior `verify-isolated.cjs` no arranca el servicio clínico; usar este runner para la versión EFT.
6. Para incluir navegador: instalar Playwright en el entorno de pruebas y Chromium; añadir `--frontend /ruta/frontend`. Configurar `HAPPY_PLAYWRIGHT_MODULE` con la ruta del módulo si no está en node_modules y `HAPPY_CHROMIUM` con el ejecutable. El runner ejecuta `scripts/mascotas-citas.e2e.cjs` del frontend.

El runner no lee `.env`, no usa RDS y crea un clúster y dos bases temporales en una carpeta nueva. Sólo escucha en 127.0.0.1. Para la prueba local habilita autenticación trust en ese clúster temporal; nunca copia esa configuración a una base existente. Arranca puertos de prueba propios y permite únicamente ese origen de prueba en CORS. Al finalizar detiene los procesos y elimina sólo el almacenamiento temporal creado por esa ejecución. Los datos existentes del equipo o de AWS no se consultan ni se borran.

## Integración posterior y límites

Antes de una instalación real, revisar y respaldar el esquema de citas, aplicar `backend/nodejs/database/mascota_cita_eft.sql` en la **base principal** y comprobar su resultado. No corresponde aplicarlo en la base clínica. Es una migración con columna nullable, índice y restricciones; no elimina registros. El archivo está en database por la organización actual de los scripts compartidos; se utiliza también para Spring.

Configurar `HP_CLINIC_URL` en el servicio principal con la URL interna real del servicio clínico (por defecto http://127.0.0.1:8082). La clínica mantiene `CLINIC_IDENTITY_URL` apuntando al servicio principal. La comunicación localhost en las pruebas no demuestra la configuración de red/HTTPS/RDS de producción.

**Hay cambio de contrato:** las citas nuevas requieren mascotaId. Deben coordinarse frontend y ambos servicios al publicar; no desplegar sólo el backend nuevo dejando un frontend antiguo enviando nombres. Los clientes históricos de Express no quedan migrados por este incremento. El código y los datos de producción no se modificaron.

Pendientes del EFT: vistas públicas/Nosotros/Contacto/Blog; gestión independiente de categorías; disponibilidad crítica de atención; historial administrativo por usuario; pacientes nuevos y reportes completos; auditoría actualizada de dependencias; ampliar cobertura, documentación final y evidencias; revisar la configuración de despliegue antes de cualquier publicación. La dirección referencial de la clínica no fue reemplazada por una inventada. No se probó todo el sitio a los tres tamaños, sólo Mis mascotas.
