# Bitácora del equipo SREI
## Steffanny Loor — Desarrollo y comunicación entre servicios

### Sesión del 20 de noviembre de 2026

**Actividad realizada:** Desarrollé los dos servicios iniciales del SREI utilizando Java y Spring Boot. El primero, `servicio-eventos`, proporciona información de prueba sobre eventos interculturales, mientras que `servicio-consulta` recupera esos datos mediante una petición REST/HTTP. Ambos servicios funcionan como procesos independientes en los puertos 8080 y 8081.

**Decisión tomada:** Elegí REST/HTTP con comunicación síncrona para la interacción inicial entre servicios, considerando su compatibilidad con Spring Boot y la facilidad para comprobar las respuestas. Documenté esta decisión en `ADR-002-comunicacion.md`.

**Resultado:** Conseguí que el consumidor consultara al proveedor y utilizara los datos recibidos para construir su propia respuesta.

### Sesión del 22 de noviembre de 2026

**Actividad realizada:** Continué con las pruebas de comunicación y mejoré el manejo de errores del servicio consumidor.

**Problema encontrado:** Cuando el proveedor no estaba disponible era necesario controlar los tiempos de espera y evitar que el consumidor dejara la solicitud sin una respuesta adecuada.

**Solución aplicada:** Configuré tiempos de espera de 500 ms para establecer la conexión y 1000 ms para recibir la respuesta, también implementé el manejo del error HTTP 503 cuando el proveedor no está disponible.

**Verificación:** Ejecuté pruebas con ambos servicios funcionando y con el proveedor apagado. Realicé cinco solicitudes de comprobación de indisponibilidad, todas devolvieron HTTP 503, con tiempos inferiores a 2000 ms.

**Evidencias:** Organicé cinco capturas en `evidencias/ejecucion/`, donde se muestran el arranque de los servicios, las respuestas HTTP 200, la comunicación REST y el manejo del error HTTP 503. También actualicé el ADR-002 con las verificaciones realizadas.

### Sesión del 03 de diciembre de 2026

**Actividad realizada:** Configuré los Dockerfiles multi-stage de los servicios de eventos y consulta, utilizando Maven y Java 21. También incorporé los archivos `.dockerignore` y la configuración inicial de variables de entorno.

**Decisión tomada:** Separar la compilación de las aplicaciones de su ejecución y mantener las credenciales fuera del código fuente.

**Evidencias:** Commits `246f40f` y `208bb3f`.

### Sesión del 04 de diciembre de 2026

**Actividad realizada:** Preparé la configuración inicial de Docker Compose con bases de datos independientes, redes, volúmenes persistentes y comprobaciones de salud.

**Verificación:** Comprobé la sintaxis del archivo Compose mediante `docker compose config --quiet`.

**Evidencias:** Commit `fc79bbd` y archivo `docker-compose.yml`.

### Sesión del 05 de diciembre de 2026

**Actividad realizada:** Documenté la estrategia de contenerización en el ADR-005 e implementé la persistencia de inscripciones en el servicio de consulta mediante PostgreSQL, Flyway y JPA. Actualicé la comunicación INT-01 para consultar eventos mediante su identificador.

**Problema encontrado:** Era necesario diferenciar los errores del proveedor,los identificadores inválidos y las respuestas sin contenido.

**Solución aplicada:** Incorporé el manejo de respuestas HTTP mediante Problem Details y agregué pruebas automatizadas al controlador de consulta.

**Verificación:** Compilé el servicio de consulta y ejecuté siete pruebas automatizadas con Maven y obtuve cero fallos y cero errores.

**Evidencias:** Commits `f1372b0`, `051c743` y `60f99b4`.

### Sesión del 06 de diciembre de 2026

**Actividad realizada:** Actualicé el ADR-005 conforme a la infraestructura integrada por el equipo, con siete contenedores, cinco redes y tres volúmenes. Completé la sección de contenerización, el resumen de los ADR-002 y ADR-005 y la declaración de uso de inteligencia artificial.

**Decisión tomada:** Documentar RabbitMQ como una tecnología fuera del despliegue ejecutable de esta entrega y mantener el Gateway como único punto de acceso publicado.

**Evidencias:** Commit `e8faaa5` y Pull Request #49.

## Washington Apunte - Arquitecto y Responsable de Calidad

### Sesión del 03 de diciembre de 2026

**Integrantes presentes:** Washington Germán Apunte Pazmiño

**Actividad realizada:** Incorporé el diagrama de contenedores v1.3 desde FORM-TL-02 (repositorio `jloors13/PFC-SREI-ALM` de Jordan, commit `cba2c08`), y como aporte propio redacté el ADR-003 para descomponer el SREI en tres microservicios independientes detrás del API Gateway.

**Decisión tomada:** Definí las rutas principales del API Gateway y los tiempos de espera por tramo para aislar fallos entre servicios.

**Evidencias:** `docs/adr/ADR-003-descomposicion.md` y diagrama de contenedores v1.3 (incorporado desde FORM-TL-02, commit `cba2c08`).

### Sesión del 04 de diciembre de 2026

**Integrantes presentes:** Washington Germán Apunte Pazmiño

**Actividad realizada:** Incorporé el contrato `openapi.yaml`, la colección de Postman y el documento del taller GA-TL-03 en mi carpeta individual junto con su enlace en el `README.md`, y creé la estructura base del proyecto `gateway` con Spring Cloud Gateway y Actuator.

**Evidencias:** `individual/washington-apunte/` y módulo `gateway/`.

### Sesión del 05 de diciembre de 2026

**Integrantes presentes:** Washington Germán Apunte Pazmiño

**Actividad realizada:** Configuré el Gateway en el puerto 8000 con rutas base, health check, timeouts de conexión (500 ms) y respuesta (1800 ms), filtro de validación JWT con `jjwt` (validación del claim `exp` y limpieza de cabeceras en rutas públicas), circuit breaker por ruta, controlador fallback en Problem Details (`503` y `504`) y su `Dockerfile`. Además, implementé `servicio-usuarios` completo (migración Flyway, entidad `Usuario`, emisión de tokens JWT, seguridad y manejo de errores) e integré todo en `docker-compose.yml` y `.env.example` junto con el perfil `poc` en `servicio-eventos`, la ruta `/api/consultas/**`, el contrato OpenAPI y las pruebas.

**Decisión tomada:** Centralicé la validación de tokens JWT en el Gateway y estandaricé las respuestas de error en formato Problem Details (`application/problem+json`) para mantener uniformidad entre servicios.

**Verificación:** Ejecuté las pruebas unitarias de los cuatro proyectos y levanté el entorno completo con Docker Compose comprobando los flujos básicos.

**Evidencias:** `gateway/`, `src/servicio-usuarios/`, `docker-compose.yml`, `api/openapi.yaml` y capturas en `evidencias/ejecucion/`.

### Sesión del 06 de diciembre de 2026 (madrugada)

**Integrantes presentes:** Washington Germán Apunte Pazmiño

**Actividad realizada:** Agregué `db-consulta`, `red-consulta` y las variables de entorno correspondientes en `docker-compose.yml` y `.env.example`, configuré pruebas de integración con Testcontainers y PostgreSQL 18 en `servicio-consulta`, actualicé el contrato OpenAPI a la versión 2.3.0 con el endpoint `/api/consultas/evento/{id}` y redacté las secciones del informe técnico (`e2-02`, `e2-03`, `e2-06`, `e2-08`, `e2-11`, `e2-12` y `e2-14`).

**Verificación:** Ejecuté las pruebas de los cuatro módulos incluyendo `servicio-consulta` con Testcontainers, medí `RNF-01` y `RNF-02` sobre la ruta con identificador y validé el contrato actualizado.

**Evidencias:** capturas `washington-23` a `washington-26`, `api/openapi.yaml` (v2.3.0) y secciones en `docs/secciones/`.

### Sesión del 06 de diciembre de 2026 (mediodía)

**Integrantes presentes:** Washington Germán Apunte Pazmiño

**Actividad realizada:** Ejecuté las pruebas de resiliencia con contenedores pausados mediante `docker compose pause` para validar el comportamiento del Gateway frente a servicios colgados, y actualicé el estado del ADR-003 a Aceptado junto con las secciones de resiliencia y cierre en el informe y en `README.md`.

**Problema encontrado:** Al pausar `servicio-eventos`, las peticiones a `/api/consultas/evento/101` devolvían `504` en aproximadamente `2,0 s` en lugar de `503`, porque el filtro `Retry` de Spring Cloud Gateway reintenta por defecto las respuestas `5xx` y el `TimeLimiter` de `2 s` cortaba el segundo intento. Además, al correr las pruebas de Maven del Gateway en la terminal fallaban por incompatibilidad de versión de Java (`class file 65.0` frente a `61.0` de Java 17).

**Solución aplicada:** Agregué `series: []` en los tres filtros `Retry` de `gateway/src/main/resources/application.yml` (commit `1392d74`) para evitar reintentos sobre respuestas `5xx` y dejar solo `ConnectException`, y configuré `JAVA_HOME` con JDK 21 en la terminal para ejecutar Maven.

**Verificación:** Repetí la prueba con `servicio-eventos` pausado pasando de 5 respuestas `504` (`2,009` a `2,131 s`) a 5 respuestas `503` directas de `servicio-consulta` (`1,016` a `1,158 s`), probé `servicio-consulta` pausado obteniendo 3 respuestas `504` (`1,812` a `1,814 s`) y luego 2 respuestas `503` inmediatas (`0,023` y `0,007 s`) al abrirse el circuit breaker, y corrí las 15 pruebas unitarias del Gateway en verde usando JDK 21.

**Evidencias:** commit `1392d74` y `docs/adr/ADR-003-descomposicion.md`.
