# Microservicio clínico Happy Paws

Servicio Java 21/Spring Boot separado, puerto 8082; utiliza una base PostgreSQL propia (`happy_paws_clinica`) y no consulta las tablas del servicio principal. `dueno_id` y `autor_id` son referencias lógicas a la identidad externa; la integridad de dueño se valida por REST, sin FK entre bases. Autenticación: revalida el Bearer JWT mediante `/api/v1/auth/me` en cada operación, falla cerrado si el servicio de identidad no responde. Para crear fichas, recepción selecciona un dueño de una cita existente; administración valida un cliente activo del listado de usuarios. No permite transferir fichas de dueño.

| Método | Ruta bajo /api/v1/clinica | Acceso |
|---|---|---|
| GET | /health | Diagnóstico operativo |
| GET | /mascotas | Personal: todas; cliente: propias |
| POST | /mascotas | Administrador/recepción |
| POST | /mis-mascotas | Dueño: nombre, especie y raza; titularidad derivada del JWT |
| GET | /mascotas/{id} | Personal o dueño de esa mascota |
| PUT | /mascotas/{id} | Administrador/recepción |
| GET | /mascotas/{id}/consultas | Personal o dueño |
| POST | /mascotas/{id}/consultas | Administrador/recepción |
| GET | /avisos | Próximas vacunas en 30 días y vencidas (propias para cliente) |
| GET | /reportes?desde=AAAA-MM-DD&hasta=AAAA-MM-DD | Administrador |

Los avisos se muestran en la web al consultar la ficha; no se envían correos ni SMS. Diagnósticos registrados por personal autorizado según los tres roles actuales; no existe un rol médico independiente. El servicio principal mantiene usuarios, catálogo y citas agrupados y su base actual. El segundo servicio no implica que cada uno de esos módulos sea independiente.

Compilar: `mvn -B clean package`. Construir imagen: `sudo docker build -t happy-paws-clinica:ep3 .`. Ejecutar con variables privadas CLINIC_JDBC_URL, CLINIC_DB_USER, CLINIC_DB_PASSWORD, CLINIC_PORT y CLINIC_IDENTITY_URL. Conectar por TLS verify-full a RDS mediante CA montada en `/run/rds-ca.pem`. No incluir credenciales en el repo. La aplicación escucha sólo en loopback; usar red host en Docker y proxy Nginx exacto para `/api/v1/clinica/`.
