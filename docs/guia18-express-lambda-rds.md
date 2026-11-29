# Guía 18 — Express, AWS Lambda y Amazon RDS

**Happy Paws | DSY1104 — Desarrollo Fullstack II**
Validación realizada el 28 de noviembre de 2026 (Chile); los registros del servidor usan UTC.

## 1. Objetivo y alcance

Recuperar el despliegue de la API REST de productos y servicios de Happy Paws y comprobar que Express en EC2 y AWS Lambda pueden leer y escribir en una base de datos compartida. Se utilizó PostgreSQL como alternativa a la base inicialmente solicitada, según la decisión del equipo durante los problemas de acceso a EC2. La aceptación de esta alternativa debe contrastarse con la guía oficial del docente.

## 2. Arquitectura y configuración

```mermaid
flowchart TD
    C[Postman / terminal] --> E[Express 5.3.0 en EC2:3001]
    C -->|HTTPS + AWS Signature v4| L[AWS Lambda: happy-paws-lambda]
    E -->|PostgreSQL / SSL| R[(Amazon RDS: happy_paws)]
    L -->|PostgreSQL / SSL configurado| R
```

| Componente | Configuración verificada |
|---|---|
| EC2 | Ubuntu 24.04, Node.js 22.23.5, npm 10.9.9 |
| Express EP3 | 5.3.0, puerto 3001; servicio systemd `happy-paws-ep3-node.service`, habilitado y activo |
| Lambda | Node.js 22.x, función `happy-paws-lambda`, handler `index.handler`, paquete ZIP, región `us-east-1` |
| Function URL | HTTPS, autenticación `AWS_IAM`, modo `BUFFERED`, CORS deshabilitado |
| RDS | PostgreSQL 18.3, base `happy_paws`, puerto 5432 |
| Cliente de respaldo EC2 | PostgreSQL 18.7; el servidor local PostgreSQL 16 se conservó |

El servicio original en el puerto 3000 y Spring Boot en el 8080 se mantuvieron separados. No se publicaron archivos `.env`, contraseñas, tokens ni claves AWS. Las variables de conexión se configuran localmente y en Lambda; `DB_SSL=true` se confirmó en Lambda. No se midió directamente el protocolo TLS negociado por Lambda.

## 3. Despliegue y recuperación

- Express: instalar dependencias con `npm ci`, configurar `.env` y certificado CA de RDS fuera del control de versiones. Arrancar con `node --env-file=.env server.js` desde `backend/nodejs`. Se configuró systemd para persistir el proceso tras el cierre de la terminal. Verificar con `systemctl is-active happy-paws-ep3-node.service` y `GET /api/health`.
- Lambda: desde `backend/lambda`, ejecutar `npm ci --omit=dev` y empaquetar `index.mjs`, `database.mjs`, `package.json`, `package-lock.json`, `global-bundle.pem` y `node_modules` en la raíz del ZIP. No incluir `.env`. Cargar en la función existente y conservar VPC, subredes y rol de ejecución. Configurar las variables `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` y `DB_SSL` sin exponer sus valores sensibles.
- Function URL: mantener `AWS_IAM`. Postman usa AWS Signature, región `us-east-1`, servicio `lambda` y credenciales temporales vigentes almacenadas de forma privada. La firma fallaba inicialmente con 403; tras eliminar espacios iniciales en región y servicio, la solicitud devolvió 200. CloudShell permitió confirmar independientemente la invocación firmada.
- RDS: antes de crear usuarios y roles se generó un respaldo custom con `pg_dump` 18.7, cuyo índice se comprobó con `pg_restore -l`. No se realizó una restauración de prueba. Se aplicaron `database/auth.sql` y `database/usuarios_roles.sql` en una transacción, conservando productos y servicios. Se creó un administrador de pruebas mediante el servicio de autenticación y BCrypt para acceder a las operaciones protegidas de Express. Las citas se reservan para la Guía 19.

## 4. Endpoints y resultados observados

| Backend | Solicitud | Resultado |
|---|---|---|
| Express | GET `/api/health` | 200, status ok |
| Express | GET `/api/saludo` y saludo con `nombre` | 200 |
| Express | GET `/api/productos`, GET `/api/servicios` | 200, registros de RDS |
| Express | POST `/api/productos` sin JWT | 401, JWT requerido |
| Express | POST `/api/auth/login`, GET `/api/auth/me` | 200, administrador |
| Express | POST `/api/productos` con JWT | 201, producto ID 3 |
| Express | PUT y GET `/api/productos/3` | 200, precio 16990 y stock 30 |
| Express | GET `/api/docs.json` | 15 rutas OpenAPI tras el cambio de dependencias |
| Lambda | GET `/api/saludo?nombre=Camilo` | 200 |
| Lambda | GET `/api/productos` | 200 |
| Lambda | POST `/api/productos` | 201, producto ID 2 |
| Lambda | GET `/api/no-existe` | 404 intencional |
| Lambda | GET `/api/productos` sin firma | 403 intencional |

Express protege las escrituras de productos mediante JWT y rol administrador; Lambda utiliza IAM para controlar su URL. No se afirma que Lambda tenga todos los endpoints de Express: se validaron saludo, consulta y creación de productos. El CRUD de servicios dispone de rutas en Swagger, pero falta adjuntar la salida reciente de POST/GET por ID/PUT/DELETE si se exige demostrar cada operación.

## 5. Integración cruzada y persistencia

1. Lambda creó el producto temporal ID 2 (`Producto prueba Lambda Guia 18`, precio 12990, stock 15); Express recuperó el mismo registro.
2. Express creó el producto temporal ID 3 (`Producto prueba Express Guia 18`, precio 14990, stock 25) mediante JWT; Lambda recuperó los tres productos.
3. Express actualizó el ID 3 a precio 16990 y stock 30; Lambda mostró ambos valores actualizados.
4. La consulta autenticada posterior a la limpieza mostró solo el producto original ID 1, `Alimento para perros`, precio 15990, stock 10. La consulta final de Express conservó también el servicio original ID 1, `Consulta veterinaria`, precio 15000. No se dispone en este paquete de la salida individual de cada DELETE.

La diferencia de representación del precio (cadena decimal en Lambda y número en Express) no alteró los valores persistidos; conviene normalizar el contrato de datos al integrar React.

## 6. Auditoría de dependencias

La auditoría inicial reportó tres vulnerabilidades moderadas vinculadas a `swagger-jsdoc@6.3.0`, `glob@11.1.0` y `minimatch@10.2.6`. La corrección se probó primero en una copia aislada con `swagger-jsdoc@6.2.8`. Se incorporaron los archivos de dependencias verificados y se ejecutó `npm ci`, `npm audit --omit=dev` y el reinicio del servicio EP3. Resultado: cero vulnerabilidades detectadas, Express activo y 15 rutas OpenAPI disponibles. Persisten avisos de paquetes obsoletos (`glob@7.1.6`, `inflight`, entre otros); una auditoría sin hallazgos no certifica ausencia de riesgos. Queda pendiente ejecutar la suite automatizada posterior a este cambio sobre una base de pruebas independiente.

## 7. Evidencias y cierre

Las capturas originales de las pruebas están en [`evidencias/guia18`](../evidencias/guia18/), con paneles de autorización ocultados cuando fue necesario. Los archivos de texto contienen extractos seleccionados de las salidas proporcionadas por el equipo, no ejecuciones nuevas.

La integración principal de la Guía 18 en AWS se encuentra validada. Antes de declarar cumplimiento total se debe contrastar la guía oficial, confirmar la evidencia individual del CRUD de servicios si corresponde, y publicar los cambios en GitHub. La integración React, el CRUD de usuarios y citas, el versionado de la API y las pruebas completas de roles se abordarán en las etapas posteriores.
