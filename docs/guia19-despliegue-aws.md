# Guia 19 - Seguridad y despliegue AWS

## Implementacion

- Autenticacion mediante JWT y BCrypt.
- CRUD de usuarios con desactivacion logica.
- Control de acceso basado en roles.
- Administrador, recepcionista y dueno de mascota.
- Gestion de citas veterinarias.
- Control de horarios duplicados.
- Revalidacion de sesiones y permisos.
- Proteccion de la cuenta administrativa.
- Versionamiento REST mediante /api/v1.
- Compatibilidad con las rutas originales.

## Infraestructura

- Node.js y Express en AWS EC2.
- Amazon RDS PostgreSQL.
- Servicio systemd en puerto 3001.
- PostgreSQL local independiente para pruebas.
- Swagger con 30 rutas documentadas.

## Resultados

- Pruebas originales: 29 aprobadas.
- Pruebas finales: 33 aprobadas.
- Pruebas fallidas: 0.
- Auditoria NPM: 0 vulnerabilidades detectadas.
- Usuarios y citas sin JWT: HTTP 401.

## Evidencias

- [Pruebas originales](../evidencias/guia19/pruebas-originales-29.txt)
- [Pruebas finales](../evidencias/guia19/pruebas-finales-33.txt)
- [Validacion AWS](../evidencias/guia19/validacion-aws.txt)
