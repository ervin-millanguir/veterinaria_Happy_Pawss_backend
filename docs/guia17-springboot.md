# Guía 17 — Spring Boot en AWS EC2

## Objetivo y entorno

Validar una API REST Java desplegada en una instancia EC2 de Happy Paws, mediante solicitudes HTTP locales y externas.

- Ubuntu 24.04.5 LTS; Java 21.0.13.1; Maven 3.8.7; Spring Boot 4.1.3.
- Proyecto: `backend/springboot`; puerto HTTP 8080; acceso SSH mediante Visual Studio Code.
- Fecha de verificación: 28 de noviembre de 2026.
- En AWS, autorizar TCP 22 y 8080 solo desde orígenes permitidos. La IP pública de EC2 y la del cliente pueden cambiar.

## Compilación y ejecución

Desde la raíz del repositorio:

```bash
cd backend/springboot
mvn clean verify
java -jar target/backend-0.0.1-SNAPSHOT.jar
```

Ejecutar el último comando solo si el puerto 8080 está libre. Mantener esa terminal abierta mientras se realizan las pruebas desde otra terminal o Postman. El despliegue verificado se inició con `nohup`; no se ha configurado arranque automático de Spring Boot.

## API REST

El controlador `SaludoController.java` utiliza `@RestController`, `@GetMapping`, `@PostMapping`, `@RequestParam` y `@RequestBody`. Las respuestas son JSON. El endpoint de eco devuelve el cuerpo recibido; no almacena datos.

| Método | Ruta | Resultado comprobado |
|---|---|---|
| GET | `/api/saludo` | 200, saludo general |
| GET | `/api/saludo?nombre=Ana` | 200, saludo personalizado |
| POST | `/api/eco` | 200, eco de JSON válido |
| GET | `/api/no-existe` | 404, ruta inexistente |
| POST | `/api/eco` | 400, JSON malformado |

En Postman, utilizar `http://IP_PUBLICA_EC2:8080` como URL base y `No Auth`. Para POST, seleccionar Body > raw > JSON. Ejemplo válido: `{"nombre":"Happy Paws","servicio":"Consulta veterinaria","precio":15000}`. Ejemplo inválido: `{"nombre":}`.

## Resultados y evidencias

La versión corregida obtuvo `BUILD SUCCESS` y 1 prueba automatizada de carga de contexto aprobada (0 fallos, 0 errores). Las cinco solicitudes locales posteriores al despliegue devolvieron los códigos esperados. Las cuatro primeras capturas corresponden al despliegue anterior a la incorporación del saludo personalizado; la quinta comprueba el cambio desde Postman. Los casos previos se volvieron a verificar localmente tras el cambio.

- [01_get_saludo](../evidencias/guia17/01_get_saludo.png)
- [02_post_eco](../evidencias/guia17/02_post_eco.png)
- [03_error_404](../evidencias/guia17/03_error_404.png)
- [04_error_400](../evidencias/guia17/04_error_400.png)
- [05_get_saludo_personalizado](../evidencias/guia17/05_get_saludo_personalizado.png)

[Registro de compilación y pruebas locales](../evidencias/guia17/resultados-terminal.txt).

Esta verificación técnica no sustituye el contraste con la guía oficial del docente.
