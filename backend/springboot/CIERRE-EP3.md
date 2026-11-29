# Candidato de cierre EP3 — 29/11/2026

Cambios: GET de catálogo requiere JWT; endpoints de horario permiten reagendar a personal autorizado y confirmar la cita; Swagger 1.3.0 con 38 rutas; Dockerfile de Java y pruebas aisladas en 18081. La prueba de contrato usa la misma base local happy_paws_test, no RDS. No se agrega ninguna tabla ni se cambia el esquema. Los endpoints técnicos health, saludo, eco y Swagger siguen públicos por motivos de guía y demostración. Express y Lambda no se modifican. Express no aplica las nuevas restricciones si se usa como respaldo, por lo que no debe exponerse públicamente sin adecuarlo.

## Validar sin tocar el servicio activo

La copia de trabajo debe ser independiente del directorio que systemd utiliza. Ejecutar `mvn -B clean verify` y luego `node --env-file=../nodejs/.env.test scripts/verify-isolated.cjs` (Node 22; dependencias de Node y base de prueba existentes). Verificar 5 pruebas Maven y 36 pruebas REST, incluyendo catálogo protegido y horario. No utilizar .env de producción. La aplicación pública continúa en 8081.

## Docker (opcional hasta validar)

Desde este directorio con el JAR compilado: `docker build -t happy-paws-spring:ep3 .`. En Linux, con permisos Docker y la misma base local aislada: `HP_TEST_DOCKER_IMAGE=happy-paws-spring:ep3 node --env-file=../nodejs/.env.test scripts/verify-isolated.cjs`. Se usa red host exclusivamente para la prueba local; Java escucha en 127.0.0.1:18081. No se incluyen secretos en la imagen. El contenedor se retira al terminar. No se debe usar esta receta con RDS de producción sin configurar la CA y entorno de manera segura.

No se ha ejecutado Maven ni Docker en el entorno de preparación. No se afirma cumplimiento de microservicios independientes, bases separadas, mapa o fichas clínicas. Reprogramar confirma el nuevo horario directamente; no incorpora aceptación separada de propuestas ni notificaciones push.
