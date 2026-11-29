# Happy Paws — Spring Boot EP3 (candidato a integración)

Base: archivo happy-paws-fuentes.zip, Git 175efd7 según el historial de la sesión. Solo reemplaza/añade archivos en backend/springboot. Express, Lambda, frontend y Nginx quedan intactos. Java 21, Spring Boot 4.1.3 (versión del proyecto), JDBC, PostgreSQL, Spring Security, Nimbus JOSE JWT y Swagger UI WebJar. API implementada en Java; no reenvía solicitudes a Express.

## Etapa 1: compilación y pruebas aisladas

Desde `/home/ubuntu/happy-paws-ep3/backend/springboot`:

```bash
set -o pipefail
mvn clean verify 2>&1 | tee "$HOME/happy-paws-spring-maven.txt"
```

Solo si Maven finaliza correctamente:

```bash
set -o pipefail
node --env-file=../nodejs/.env.test scripts/verify-isolated.cjs 2>&1 | tee "$HOME/happy-paws-spring-contrato.txt"
```

El verificador comprueba que la base sea `happy_paws_test` local, lanza Java en 127.0.0.1:8081, espera un health de Spring y ejecuta las 35 pruebas adaptadas del backend original. Crea y limpia datos de prueba mediante el cliente PostgreSQL de Node; no carga Express. No ejecutar con `.env` real. Requiere Node 22, dependencias Node instaladas, esquema y credenciales de la base de pruebas existentes. Si falla la inicialización revisar `target/spring-isolated.log` (no compartir secretos). No lanzar otro proceso en 8081 durante la prueba.

## Etapa 2: RDS (solo después de aprobar las pruebas)

El script `scripts/run-rds.cjs` utiliza la configuración del `.env` de Node, exige SSL con verificación de hostname y CA de RDS, y escucha solo en loopback 8081. No aplica migraciones ni cambia Nginx. No se debe activar todavía. Para una prueba controlada posteriormente: `node --env-file=../nodejs/.env scripts/run-rds.cjs`. No exponer las credenciales ni usar esta configuración para pruebas que escriban datos masivos. Antes de publicar, validar con React, revisar límites de login detrás de Nginx, revocar JWT expuestos/rotar secretos y credenciales, y establecer systemd y rollback del proxy.

## Contratos

Conserva `/api` y `/api/v1`, rutas de registro históricas, login, me, CRUD y baja lógica de usuarios, CRUD de productos y servicios, citas propias/general y actualización de estado. Los hashes BCrypt no se devuelven. JWT HS256 con emisor/audiencia/expiración, rol y cuenta revalidados en DB. Swagger local `/api/docs/` y JSON `/api/docs.json` (especificación mantenida explícitamente). El saludo/eco de Guía 17 conserva la identidad Spring Boot. El catálogo GET sigue público para compatibilidad con React; contrastar con pauta. Validaciones y mensajes no son idénticos carácter por carácter; la suite de contrato comprobará las funciones centrales.

## Límites y estado de validación

- Validación realizada aquí: análisis de sintaxis Java por javac (sin resolver dependencias), validación JSON y sintaxis de scripts Node. No se pudo compilar ni ejecutar Maven/DB en el entorno de generación. No se afirma que las pruebas estén aprobadas.
- El backend Java es un candidato a probar, no un reemplazo desplegado. Se mantiene la base existente; no satisface por sí solo el requisito de microservicios independientes, bases separadas o Docker. No se agregan funcionalidades clínicas, mapa ni reprogramación de citas que no existían en Express.
- El limitador de login usa la dirección de conexión directa; detrás de Nginx será compartida si no se configura un proxy de confianza. Debe ajustarse antes de una puesta en producción general. No hay revocación inmediata individual de JWT ni cambio de contraseña vía API.
- OpenAPI se mantiene en un JSON estático con rutas y esquemas de entrada; no genera documentación desde anotaciones. Revisar respuestas y contratos completos para la entrega.
