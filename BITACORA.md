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

## Jordan Loor — Requisitos y documentación — TA-PFC-E2

Este registro se incorporó el 6 de diciembre de 2026 a partir del historial del repositorio, los archivos de trabajo y las comprobaciones de esta entrega. Las fechas de los commits conservan la zona UTC−05:00; identifican el registro del cambio en Git y no prueban por sí solas el momento de publicación en GitHub. El alcance de la asistencia técnica se declara en el informe.

### 3 de diciembre de 2026 — Base del contrato REST

**Actividad:** Se definió la base de `api/openapi.yaml` para E2, con el Gateway como servidor de entrada, seguridad JWT Bearer, parámetros de paginación y el listado de eventos. La descripción sirvió como punto de integración para las operaciones de los servicios.

**Decisión técnica:** Conservar una sola especificación OpenAPI del PFC y separar la dirección pública del Gateway de los puertos internos. La paginación utiliza `page` desde cero y `size` con máximo de 50.

**Resultado y evidencia:** Base versionada del contrato en [0f5bd87](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/0f5bd879bd2cf971de015d998bf9beee68cc9487). Las ampliaciones de autenticación y consulta se incorporaron después; no se atribuyen a esta versión inicial.

### 4 de diciembre de 2026 — Contrato de eventos y servicio con persistencia

**Actividad:** Se adaptaron al contrato de E2 las operaciones de eventos y borradores procedentes del taller OpenAPI. Se conciliaron el servidor Gateway 8000, los nombres de campos, la paginación y el formato Problem Details. La copia del taller permanece en `docs/api/` para conservar su procedencia.

**Problema y decisión:** El contrato del taller y la base de E2 tenían diferencias de rutas, seguridad, paginación y representaciones. La adaptación se hizo en `api/openapi.yaml`, manteniendo el taller como una entrega identificable, en lugar de presentar ambas versiones como si fueran la misma.

**Actividad técnica:** Quedaron incorporadas las consultas de eventos con PostgreSQL y Flyway, `GET /api/v1/eventos` y `GET /api/v1/eventos/{id}`, validación de parámetros, manejo de errores, pruebas del servicio y Dockerfile. Los borradores quedaron especificados en el contrato, sin presentarlos como funcionalidades implementadas.

**Resultado y evidencia:** Adaptación del contrato en [0b3662d](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/0b3662d035b25a0c6e3eab3ec7c548c4945110b6) e implementación del servicio en [ed5d3cd](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/ed5d3cd08b28897274150a6412bfa1df0d1a1002), integrada mediante el [PR #24](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/24). El código y las instrucciones están en `src/servicio-eventos/`.

### 5 de diciembre de 2026 — Documento acumulativo y comunicación asíncrona

**Actividad:** Se reorganizó el documento acumulativo en Partes I y II, se actualizó la portada a versión 2.0 y se incorporaron los apartados de contrato REST, comunicación asíncrona, trazabilidad, aportes y declaración de IA. Se corrigió el nombre institucional y se incluyeron resúmenes de decisiones y metas de los indicadores.

**Decisión técnica:** Conservar el análisis histórico de E1 separado del estado de E2. El acuerdo del equipo mantiene RabbitMQ, el exchange topic `srei.eventos` y los eventos `evento.aprobado`, `evento.actualizado` y `evento.cancelado`. ADR-004 distingue ese acuerdo de la especificación detallada propuesta y de la integración efectiva del broker, ausente del Compose revisado.

**Comprobación:** El validador documental de eventos aceptó tres ejemplos y rechazó siete casos inválidos. Esta comprobación valida los esquemas, no la publicación o el consumo en RabbitMQ. Se revisó la compilación y el PDF del avance documental con la asistencia declarada.

**Resultado y evidencia:** [4f6f30a](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/4f6f30ad59a42e71db36861dedaf2b4b52e33476) y [b758d7b](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/b758d7b15164a573cbdd19ad7c7406de0d0e4366); integración mediante el [PR #37](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/37). Archivos relacionados: `docs/adr/ADR-004-comunicacion-sincrona-asincrona.md`, `api/eventos.schema.json`, `api/validar-eventos.py` y `docs/fuentes/validacion-esquemas-eventos.json`.

### 6 de diciembre de 2026 — Coherencia del informe e integración

**Actividad:** Se incorporaron el registro de cambios respecto de E1 y la actualización de CAP/PACELC y riesgos. La explicación del contrato se concilió con OpenAPI v2.3.0: diez operaciones descritas, seis implementadas y cuatro de borradores solo especificadas. Se actualizaron trazabilidad y aportes para incluir las operaciones y cambios reales del equipo.

**Problemas tratados:** La matriz aún indicaba que autenticación no figuraba en el contrato y el apartado REST describía la versión 2.1.0. También se distinguió el tiempo de respuesta de RNF-02 de su código HTTP: una respuesta 504 anterior a dos segundos no satisface por sí sola el requisito de obtener 503.

**Resultado y evidencia:** [616fdc6](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/616fdc6fe9782afd05f8bbba44c79c77466a06cc), integrado mediante el [PR #45](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/45). Los apartados son `e2-01-registro-cambios.tex`, `e2-04-contrato-api.tex`, `e2-09-trazabilidad.tex`, `e2-10-cap-pacelc-riesgos.tex` y `e2-13-aportes.tex`. La salida estática de Redocly se conserva en `docs/fuentes/validacion-openapi-v2.3.0.txt`.

### 6 de diciembre de 2026 — Comprobación local y capturas personales

**Preparación y comprobación asistida:** Se inició Docker y se levantó la PoC con `docker compose up --build -d`, usando un `.env` local ignorado por Git. En la comprobación posterior hubo siete contenedores saludables y nueve resultados esperados: registro 201, login 200, listado 200, detalle 200, consulta integrada 200, identificador no positivo 400, recurso inexistente 404, rechazo sin token 401 y refresco 200.

**Problema observado:** Dos intentos previos produjeron 504, uno al registrar y otro al listar eventos. Se conservaron esos fallos junto con la corrida posterior correcta en `evidencias/ejecucion/jordan-e2-verificacion.json`. La causa de los fallos iniciales no quedó determinada; la corrida correcta no se presenta como prueba de que el problema haya desaparecido.

**Ejecución personal:** Jordan ejecutó desde VS Code la validación de OpenAPI y la consulta autenticada al Gateway. La primera captura muestra contrato válido y dos advertencias, con hora final 15:35:39. La segunda muestra `GET /api/consultas/evento/101`, HTTP 200 y el JSON del evento, entre 15:39:43 y 15:39:45. Ambas incluyen usuario, equipo y fecha del 6 de diciembre, sin mostrar el token ni la clave.

**Resultado y evidencia:** [21e9dbe](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/21e9dbebd8998c278010b5fb0123834cda467911), integrado mediante el [PR #46](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/46). Se conservaron `evidencias/ejecucion/jordan-01-openapi-validado.png` y `jordan-02-gateway-con-token.png`, sus huellas en `docs/fuentes/capturas-jordan-E2.json` y el procedimiento reproducible en `scripts/capturas-e2.ps1`.

**Documentación y fuentes:** Se añadieron las capturas al inventario y como figuras del informe, se actualizaron los aportes de los PR #44 y #45 y se contrastaron cuatro artículos recientes con DOI antes de incorporarlos con citas pertinentes. Los metadatos se conservan en `docs/fuentes/referencias-nuevas-E2.json`. Se comprobó una compilación temporal de revisión con las figuras; `docs/main.pdf` se conservó para el cierre integrado del equipo.

### 6 de diciembre de 2026 — Sesión de diseño de la arquitectura

**Participantes:** Washington Apunte, Jordan Loor y Steffanny Loor. Las dos capturas de la reunión virtual muestran la fecha del 6 de diciembre y la hora 19:11.

**Actividad realizada:** Durante la sesión dibujamos a mano el bosquejo de la descomposición del SREI en los servicios de usuarios, eventos y consulta, junto con las rutas del API Gateway. Revisamos el recorrido de las solicitudes desde el cliente hasta el servicio correspondiente y la comunicación REST/HTTP entre consulta y eventos mediante INT-01.

**Acuerdos revisados:**

- El Gateway es el único componente que publica el puerto 8000 al equipo anfitrión; los microservicios permanecen en la red interna.
- Cada servicio utiliza su propia base de datos: `db-usuarios`, `db-eventos` y `db-consulta`. El acceso a datos de otro servicio se realiza por su API, sin consultar directamente una base ajena.
- Ante fallos de un servicio, el circuit breaker del Gateway permite rechazar llamadas con 503 cuando el circuito está abierto. Esta respuesta se distingue del 504 que puede producir el agotamiento del tiempo de espera.

**Resultado:** Se dejó un bosquejo de la distribución de servicios, sus bases y las rutas del Gateway. La sesión permitió revisar el punto de entrada único, la propiedad de los datos y el comportamiento esperado ante fallos.

**Evidencias:** Se conservaron tres imágenes originales, sin modificar sus datos visibles: [bosquejo a mano](evidencias/diseno/boceto-arquitectura-e2-2026-12-06.jpeg), [primera captura de la reunión](evidencias/diseno/sesion-arquitectura-e2-2026-12-06-01.png) y [segunda captura de la reunión](evidencias/diseno/sesion-arquitectura-e2-2026-12-06-02.png). Ambas capturas corresponden a momentos de la misma reunión.

### 6 de diciembre de 2026 — Decisión de cierre del despliegue

**Actualización confirmada por el equipo:** Se mantiene RabbitMQ como decisión de diseño y se acuerda no agregarlo al Compose de E2 al cierre. El motivo comunicado es conservar el entorno de siete contenedores y las capturas y videos obtenidos, sin introducir una integración nueva que no alcance a verificarse. Se priorizan la evidencia del bosquejo, la bitácora, el video grupal unido, su enlace único y la compilación del informe. El alcance implementado y la propuesta de mensajería se distinguen en ADR-004 y en el apartado de comunicación.

### Procedencia del taller GA-TL-04

Las transferencias del taller y su corrección documental son actividades relacionadas, pero distintas de E2. Los commits [9bd6ddc](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/9bd6ddcd636ba92d72549ffaed6915898e394f46) y [9b6f611](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/9b6f61195d082065e907d2815061558e706e5ad2) corresponden a la transferencia del mismo trabajo; no se cuentan como dos desarrollos nuevos. [ea50607](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/ea506074eb06e5b006e6ef4d1deaa45fcb3f7c84) registra la corrección documental de GA-TL-04. La adaptación específica para E2 se identifica por separado en [0b3662d](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/0b3662d035b25a0c6e3eab3ec7c548c4945110b6).

### 6 de diciembre de 2026 — Registro de cierre mediante issues

**Actividad:** Se registraron los aportes de Jordan ya publicados y comprobados: contrato y consultas de eventos, documentación y trazabilidad, y capturas personales y evidencias de diseño.

**Evidencias:** [61](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/issues/61), [62](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/issues/62), [63](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/issues/63). Los tres issues están asignados a `jloors13` y cerrados. Sus cuerpos enlazan los commits y PR correspondientes.

**Procedencia:** Los issues se registraron al cierre de E2; no se presentan como tareas abiertas al inicio ni como actividad en fechas anteriores.


## PE-U2 — Equipo ALM

### 8 de diciembre de 2026 — PE-U2: preparación del entorno y herramientas

**Trabajo realizado:** se revisaron la consigna y el reparto del equipo ALM y se preparó la carátula en LaTeX con identificación, paralelo B y enlace al repositorio del PFC. Se comprobó que el PDF tiene una página y la URL completa en una línea.

**Configuración:** se amplió `docker-compose.yml` con Portainer, almacenamiento persistente y puertos configurables desde `.env`. Se separó el entorno de PE-U2 mediante el nombre de proyecto `srei-pe-u2-alm` y se limitó la publicación de puertos a la interfaz local. Se actualizaron `.env.example`, `.gitignore` y la sección de PE-U2 del README.

**Herramientas:** se prepararon `experimentos/b1_imagenes.py`, los Dockerfiles de una etapa y multietapa, el healthcheck Java común y el protocolo B1. Se incorporaron `experimentos/b2_recuperacion.py`, su protocolo y `experimentos/sellar_csv.py`. Se verificó la sintaxis de los scripts y el cálculo de hashes, incluido el rechazo de sobrescritura de un manifiesto existente.

**Análisis y ensayo B1:** se preparó `analysis/analizar_b1.py` para generar tablas CSV y LaTeX y cuatro gráficos. Se ejecutó un ensayo técnico con una repetición por variante, que registró construcción sin caché, arranque saludable y reconstrucción con caché después de un cambio de código en una copia temporal. Ambas imágenes alcanzaron estado saludable. Se conservaron los CSV originales, los logs, las plantillas utilizadas y los gráficos identificados como ensayo.

**Comprobaciones del sistema:** se verificaron registro, login, consultas autenticadas, rechazo de peticiones sin token o con token inválido y comunicación entre servicios. Se observaron respuestas iniciales 504 en registro y 503 en consulta integrada; las ejecuciones posteriores completaron el flujo con los estados esperados. Se conservó el almacenamiento del entorno anterior al separar los proyectos.

**Evidencias:** [CSV, logs, plantillas, gráficos y hashes del ensayo](evidencias/pe-u2/preparacion-20261208/).

### 9 de diciembre de 2026 — PE-U2: base de seguridad y persistencia

**Sesión:** trabajo local de Jordan Loor, sin reunión grupal registrada. Las comprobaciones de esta sesión se ejecutaron de forma automatizada en el entorno local; no se registran como una demostración o revisión manual del estudiante.

**Trabajo:** incorporación del contrato grupal FORM-TL-03 v1.0.0 desde el commit ad337d7 de PFC-SREI-API-ALM, conservando el contrato individual de GA-TL-04 y su procedencia. Se documentó Location en el 201 de propuestas. Se incorporaron validación JWT HS256 dentro de servicio-eventos, autorización por rol, identidad UUID obtenida del token y la migración V3 para catálogos/borradores, con propietario, idempotencia y restricciones de integridad. Las migraciones previas de E2 se conservaron.

**Problema resuelto:** exigir JWT a toda lectura del servicio habría impedido la consulta interna de servicio-consulta, que no reenvía el token. Se conservó la lectura de detalles de eventos aprobados y se comprobó la compatibilidad con pruebas y con el flujo desplegado.

**Comprobaciones:** `mvnw.cmd -B -f src/servicio-eventos/pom.xml test`, con JDK 21.0.13 y PostgreSQL de Testcontainers: 33 pruebas, cero fallos, cero errores y cero omisiones. Después se reconstruyó servicio-eventos y se levantó exclusivamente el proyecto `srei-pe-u2-alm`, sin borrar volúmenes. Se verificaron las migraciones 1, 2 y 3 como aplicadas.

**Resultados HTTP observados:** registro ficticio 201, login 200, listado autenticado 200 y consulta integrada de E2 200. Directamente contra servicio-eventos, token ausente, inválido, caducado, firma distinta o cabeceras de identidad sin JWT: 401. JWT de ASISTENTE al intentar crear borrador: 403. Un JWT DOCENTE de prueba superó el filtro y obtuvo 404 porque el POST todavía no tiene controlador; no se cuenta como endpoint funcional. El listado sin JWT a través del Gateway devolvió 401 por la regla conservada de E2.

**Evidencia:** [registros y procedencia de la sesión](evidencias/pe-u2/base-seguridad-20261209/), con salida Maven, construcción, arranque, estados HTTP, estado de contenedores, hashes de fuentes y SHA256SUMS. No se guardaron contraseñas ni tokens. Corresponde a un ensayo de integración, no a resultados definitivos de B1, B2 o B3 ni a capturas personales.

**Integridad de datos:** se añadió `data/** -text` a `.gitattributes` para impedir la conversión automática de finales de línea en los datos crudos y sus manifiestos. Se comprobó con `git check-attr text` sobre rutas representativas de CSV y SHA256SUMS; Git devolvió `text: unset`. No se modificaron archivos de datos.

### 9 de diciembre de 2026 — PE-U2: Implementación de POST /api/v1/borradores

**Sesión:** Trabajo local de Washington Apunte en la noche (commits entre las 22:40 y las 23:43).

**Trabajo:** Terminé el endpoint `POST /api/v1/borradores` en `servicio-eventos` con las entidades `TipoEvento` y `Lugar`, el servicio con validaciones, aforo según tipo de espacio e idempotencia con `Idempotency-Key` (SHA-256), el controlador (`201` con `Location` y `200` si se repite) y la migración `V10` con datos de catálogo; subí mi parte con el PR #69.

**Problema resuelto:** Cambié `abierto` por `tipoEspacio` (`String`) en `Lugar` para que coincidiera con la tabla `V3` y no fallara Hibernate, y truncué `fechaCreacion` a microsegundos en `BorradorRespuesta` porque PostgreSQL recorta los nanosegundos y el `200` repetido salía distinto al `201`.

**Comprobaciones:** Probé el endpoint a mano pasando por el gateway con Docker Compose (`201`, `200`, `400`, `404`, `401` y `403`) usando usuarios locales que no subí al repositorio.

**Evidencia:** Comprobaciones hechas a mano en local, sin capturas guardadas.

### 10 de diciembre de 2026 — PE-U2: Medición definitiva y análisis del experimento B1

**Sesión:** Trabajo local de Washington Apunte en la mañana (primera medición a las 10:59 hora de Ecuador y commits entre las 11:19 y las 11:35).

**Trabajo:** Arreglé `experimentos/b1_imagenes.py` (commit `04ea9f5`) para que el comentario de prueba incluya variante, repetición y sesión, y corrí la medición definitiva de B1 con n = 3 repeticiones en orden alterno. Guardé la hipótesis en `entorno.json` antes de la corrida definitiva (aunque la escribí después de ver el primer ensayo piloto), anoté los datos del equipo en `entorno-manual.txt`, sellé el CSV y generé la tabla y los gráficos con `analizar_b1.py`.

**Problema resuelto:** Eliminé el sesgo de caché en `con_cache_cambio` donde `multi` reutilizaba las capas de `single` porque ambas recibían el mismo comentario, y forcé el agregado de los archivos `*.log` con `git add -f` después de revisar que no tuvieran claves ni tokens.

**Comprobaciones:** Revisé los logs de la corrida definitiva para confirmar que `COPY src` y `mvn package` sí se volvieron a ejecutar en `multi`, y verifiqué los hashes en `SHA256SUMS`.

**Evidencia:** Datos sellados en `data/b1-washington-20261210/` y resultados en `analysis/resultados-b1-washington-20261210/`, integrados a `main` en los PR #71 y #72.

### 10 de diciembre de 2026 — PE-U2: listado de eventos del contrato grupal

**Integrante:** Jordan Loor. Trabajo local con comprobaciones automatizadas.

**Trabajo realizado:** se ajustó GET /api/v1/eventos a pagina desde 1, tamano entre 1 y 50 y fecha opcional. La respuesta utiliza eventos y los campos de publicación de FORM-TL-03, con orden estable por inicio e id. El filtro por fecha usa el día de Ecuador. Se agregó V11 para conservar los datos de publicación sin alterar las migraciones ni completar artificialmente los registros históricos de E2.

**Problemas resueltos:** se permitió el GET público en el Gateway conservando JWT en las escrituras; se ajustó el error de paginación del listado al contrato y se separó la ruta del controlador ficticio de pruebas de seguridad del POST real de borradores integrado por Washington.

**Comprobaciones:** servicio-eventos: 34 pruebas; Gateway: 16 pruebas. Cero fallos, errores u omisiones. Se verificaron primera y segunda página, esquema de publicación, fecha local frente a UTC, exclusión de cancelados, lista vacía, página grande y parámetros inválidos. Las publicaciones de prueba se insertaron exclusivamente en PostgreSQL temporal de Testcontainers. Se conservaron pruebas del detalle histórico y de seguridad.

**Comprobación desplegada:** se reconstruyeron servicio-eventos y Gateway y se verificó el GET público por el puerto local 18000. La ejecución capturada devolvió 200 para el listado, 400 para pagina=0 y 401 para el POST de borradores sin token. El listado no tenía publicaciones; los datos históricos de E2 se conservaron. Durante los intentos se observó un 504 intermitente; la consulta directa posterior respondió 200 y cinco consultas por Gateway devolvieron 200 entre 50 y 315 ms. Se conservó el diagnóstico, sin atribuir una causa no comprobada.

**Evidencias:** [pruebas automatizadas y hashes de fuentes](evidencias/pe-u2/listado-20261210/), [captura original](evidencias/pe-u2/listado-20261210/captura-http-20261210-205120/jordan-get-y-rechazo-sin-token.png), [log de la misma ejecución](evidencias/pe-u2/listado-20261210/captura-http-20261210-205120/http.log), [hashes de imagen y log](evidencias/pe-u2/listado-20261210/captura-http-20261210-205120/SHA256SUMS) y [diagnóstico del 504](evidencias/pe-u2/listado-20261210/diagnostico-504/).

**Integración comprobada:** se combinaron las entradas de ambos integrantes y las pruebas del POST real, idempotencia e identidad JWT; se conservaron los conteos de migraciones que incluyen V11. La ejecución conjunta completó 35 pruebas de servicio-eventos y 16 del Gateway, sin fallos, errores u omisiones. [Registros y hashes de la integración](evidencias/pe-u2/integracion-20261210/).

### 11 de diciembre de 2026 — PE-U2: diagnóstico del Gateway y preparación de B2

**Integrante:** Jordan Loor. Comprobaciones automatizadas en el entorno local.

**Trabajo realizado:** se prepararon la hipótesis y el protocolo de B2 en LaTeX antes del ensayo. Se ajustó el ejecutor para distinguir ensayo y sesión definitiva, registrar el calentamiento, admitir el GET público sin token y mostrar la base detenida como exited. Se verificó la etiqueta del proyecto local antes de provocar fallos y se conservó una copia con hash de la hipótesis.

**Diagnóstico:** se registraron 30 consultas: la primera respondió 504 y las otras 29 devolvieron 200, incluidas las realizadas tras tres reinicios del Gateway. Se conservaron los límites de espera originales. El fallo inicial no se atribuye a una causa específica sin evidencia adicional.

**Ensayo B2:** se ejecutó una repetición técnica. La secuencia HTTP fue 200 con la base disponible, 503 con la base detenida, 200 tras restaurarla y 200 al recuperar el servicio. La terminación controlada de la JVM mediante SIGTERM incrementó RestartCount de 0 a 1 y la recuperación de salud y API se observó en 29,16 s. Se conservaron el CSV original, los sondeos, las versiones y las fuentes utilizadas. El ensayo se identifica separado de las cinco repeticiones definitivas.

**Documento y evidencia:** el fragmento LaTeX compiló y se revisó sin desbordes. [Diagnóstico, ensayo técnico, entorno y hashes](evidencias/pe-u2/preparacion-b2-20261211/).

**Medición definitiva B2:** se completaron cinco repeticiones, con diez consultas de calentamiento y ventanas de observación iguales de 30 s. Las cinco secuencias fueron HTTP 200, 503 con la base detenida, 200 al restaurarla y 200 tras reiniciar automáticamente el servicio mediante una terminación controlada SIGTERM. La recuperación media fue 23,23 s, con valores entre 22,56 y 24,35 s; las cinco quedaron por debajo de la meta previa de 90 s. RestartCount aumentó una unidad en cada repetición. Se verificaron los 20 registros y el sello SHA256 del CSV original en [datos definitivos](data/b2-jordan-20261211-02/).

**Capturas personales:** se conservaron dos imágenes originales de un ensayo separado de una repetición con pausas manuales: base detenida con HTTP 503 y recuperación con HTTP 200. Ese ensayo no se suma a las cinco repeticiones definitivas. Las imágenes, su procedencia y sus registros están en [evidencia de capturas](evidencias/pe-u2/b2-capturas-20261211-01/).

**Análisis de B2:** se generaron dos tablas LaTeX, dos gráficas y resúmenes CSV con el analizador de César Macías, conservado sin cambios desde su commit de origen. Se contrastaron las medias por fase y la media y desviación de recuperación con los datos originales, y se volvió a verificar el sello del CSV. Se preparó la sección de resultados, interpretación y límites de B2, con las dos capturas del ensayo separado. El documento compiló desde una copia limpia de sus fuentes y figuras, sin referencias sin resolver ni desbordes. [Resultados generados](analysis/resultados-b2-jordan-20261211/), [fuente LaTeX](docs/pe-u2-b2.tex) y [PDF de B2](docs/pe-u2-b2.pdf).

**Integración documental:** se preparó el archivo principal de PE-U2 con portada del equipo ALM, roles, correspondencia de las tres operaciones con FORM-TL-03 y metodología de medición. Se incorporaron directamente la tabla y las gráficas de B1 aportadas por Washington y la sección de B2, conservando las fuentes y resultados de cada integrante. Se distinguió el contrato del PUT de la prueba de autorización con controlador ficticio. Se corrigió el encabezado del README y se documentaron el compilador y los comandos de reproducción. El PDF de nueve páginas compiló desde una copia limpia de fuentes y figuras, sin advertencias de LaTeX, y se revisaron todas sus páginas. [Archivo principal](docs/pe-u2.tex) y [PDF integrado](docs/pe-u2.pdf).

**Referencias y aportes:** se incorporaron dos referencias de la sesión documental: un artículo de 2022 contrastado con Crossref, la editorial y la indexación de la revista, y el RFC 9457 de 2023. Se añadieron citas en implementación y metodología, una tabla de 27 contribuciones con sus commits de origen y las integraciones de Jordan por separado. El documento compiló con pdfLaTeX, Biber y dos pasadas finales de pdfLaTeX, sin advertencias ni referencias sin resolver.

**Comprobación JWT:** se preparó el guion compatible con Windows PowerShell para registrar una cuenta sintética ASISTENTE, obtener el token por login y contrastar acceso sin token, token válido y firma alterada. El ensayo completo registró 401, 403 y 401. Dos intentos previos presentaron 504, uno al registrar la cuenta y otro al consultar la ruta protegida; sus logs locales se conservaron. No se modificaron los límites del Gateway ni se atribuyó una causa específica al fallo intermitente. El guion no imprime ni guarda claves o tokens.

**Evidencia personal JWT:** se incorporó la captura original aportada por Jordan junto con el log de su misma ejecución. Se comprobaron usuario, equipo, fecha y correspondencia entre hora local y UTC. La secuencia fue 401 sin token, 403 con JWT válido de ASISTENTE y 401 con firma alterada. La imagen se copió sin transformaciones, se sellaron sus archivos con SHA256 y se añadió la evidencia al informe. [Captura y registros](evidencias/pe-u2/jwt-20261211/captura-jwt-20261211-163004/).

### 11 de diciembre de 2026 — PE-U2: correcciones de la revisión del PUT

**Integrante:** Jordan Loor. Comprobaciones automatizadas en una copia de trabajo basada en los cambios de César.

**Trabajo realizado:** se exigió la presencia de aforo en la solicitud del PUT, conservando null para lugares abiertos. Se agregó una prueba que contrasta campo omitido y null explícito. En Postman se separaron tokenDocente y tokenCoordinador, se parametrizó el evento y se agregó una consulta del listado que compara los datos persistidos con los enviados al PUT. Se eliminan los resultados esperados anteriores al iniciar cada actualización.

**Comprobaciones:** 45 pruebas del servicio sin fallos, errores ni omisiones. Los seis scripts Postman pasaron la revisión de sintaxis y siete comprobaciones simuladas verificaron resultados correctos y detección de identificadores, campos y lecturas incorrectas. Estas comprobaciones de scripts son distintas de ejecutar la colección completa contra el despliegue.


### 11 de diciembre — integración documental y B3

Se actualizaron el contrato implementado y la tabla de aportes con el PUT real de César y las correcciones de aforo y aserciones Postman. Se integraron arquitectura, contenerización, discusión de B1, resultados de B3, conceptos de la unidad y conclusiones; la bibliografía utiliza metadatos contrastados con Crossref y fuentes editoriales.

Se incorporó Nginx 1.30.9 al recorrido del Gateway y se validó su configuración. Un ensayo separado comprobó el reparto entre tres upstreams. La sesión definitiva data/b3-jordan-20261211-01 completó tres repeticiones por escenario, 500 solicitudes y 20 usuarios por ejecución, con 3000 solicitudes y cero errores. Los seis CSV se sellaron antes del análisis. analysis/analizar_b3.py generó las tablas y la gráfica; los resultados conservan la variabilidad observada y no respaldan la mejora planteada. Se restableció una réplica sin eliminar volúmenes.

Se incorporó la captura personal de Jordan de los resultados registrados de B3, con su archivo original, procedencia y SHA256. El informe distingue la hora de consulta de la hora de medición y conserva las cifras originales. Se actualizó la declaración del apoyo de IA y se compiló el informe con la evidencia incorporada.

### 11 de diciembre de 2026 — PE-U2: Revisión del informe, pruebas de despliegue y declaración de IA

**Integrante:** Washington Apunte

**Trabajo realizado:** Revisé y reescribí con mis palabras partes de las secciones de arquitectura (`docs/secciones/pe-u2-02-arquitectura.tex`, aclarando el puerto `8000` frente al `18000` usado por Jordan) y de Dockerfile/Compose (`docs/secciones/pe-u2-03-dockerfile-compose.tex`, incorporando el detalle de `.dockerignore`, la política `restart: unless-stopped` y Portainer). Corregí la lectura de los resultados de B1 frente a mi hipótesis en `docs/secciones/pe-u2-06-b1-discusion.tex` y aclaré en `docs/secciones/pe-u2-06-b1-resultados.tex` que las plantillas las preparó Jordan. Además, agregué mi subsección de declaración de uso de IA (`docs/secciones/pe-u2-12-ia.tex`) y la subsección con la comprobación del despliegue (`docs/secciones/pe-u2-03-dockerfile-compose.tex`).

**Comprobaciones:** Probé un clon limpio de `main` con los 9 contenedores en estado `Healthy` y ejecuté la secuencia por el Gateway (`201` al crear, `200` en la repetición, `200` en el `GET`, `200` en el `PUT`, `401` sin token y `403` con rol incorrecto); esa prueba se hizo a mano y no quedó grabada en un archivo. Después realicé la corrida registrada en `WASHING-PC`: `75,1 s` hasta quedar `Healthy`, parada manual de `servicio-eventos` con `504` en el Gateway y recuperación en `17,3 s`. También corrí las pruebas de la rama de César, obteniendo `44` pruebas y `0` fallos.

**Evidencia:** [evidencias/pe-u2/despliegue-washington-20261211/](evidencias/pe-u2/despliegue-washington-20261211/) con [transcripcion.txt](evidencias/pe-u2/despliegue-washington-20261211/transcripcion.txt) y su [SHA256SUMS](evidencias/pe-u2/despliegue-washington-20261211/SHA256SUMS).

### 12 de diciembre de 2026 — PE-U2: cierre del PUT, analizador B2 y corrida real de Postman

**Integrante:** César Macías

**Trabajo realizado:** Entre el 9 y el 12 de diciembre armé el entorno (`3c37972`) y la colección de Postman (`241b685`) basados en FORM-TL-03, y escribí `analysis/analizar_b2.py` (`1afaa8b`) para validar el sello SHA-256 de `b2.csv` y generar las tablas y gráficas de B2. En `servicio-eventos` implementé `PUT /api/v1/eventos/{id}` por partes: DTOs (`6949386`), excepción y respuesta `409` en `ApiExceptionHandler` (`bf8a0e8`), adaptación a `Evento` y la migración `V11` junto con el evento de prueba `id = 3` en `V12` para el perfil `poc` (`7999b5c`), `EventoEdicionService` (`9fdbc76`) y `EventoEdicionController` con sus pruebas reales en `EventoEdicionPeU2Tests` y `BasePeU2Tests` (`34e543f`). Por último, cambié `"lugarId": 5` por `"lugarId": 3` en los dos cuerpos `PUT` de la colección Postman (`10183d2`), porque en `V10` solo existen lugares del 1 al 4 y con 5 habría fallado con `404`.

**Comprobaciones:** Levanté los 9 contenedores en mi equipo (`Macias`, usuario local de Windows `macias\klaus`) con `docker compose up -d --build --wait` hasta verlos `Healthy`. Registré las cuentas `docente.demo@uteq.edu.ec` y `coordinador.demo@uteq.edu.ec` (el primer intento de registro dio `504` en frío, aunque el usuario sí se guardó porque al reintentar devolvió `409`), actualicé sus roles por SQL en `db-usuarios` y cargué ambos JWT en el entorno `srei-local-pe-u2`. En la primera sesión (`12:03:12 AM` y `Rerun` `12:04:28 AM`) pasaron las 5 peticiones con 13/13 aserciones; más tarde, al notar que la captura de terminal mostraba la clave de demostración anterior, roté las contraseñas de ambas cuentas y repetí ambas capturas a las `6:29 PM` – `6:30 PM` sin credenciales ni tokens visibles (`13/13` aserciones aprobadas en `3 s 489 ms`, `Avg. Resp. Time: 317 ms`).

**Evidencia:** [evidencias/pe-u2/postman-cesar-20261211/](evidencias/pe-u2/postman-cesar-20261211/) con [cesar-01-postman-runner.jpg](evidencias/pe-u2/postman-cesar-20261211/cesar-01-postman-runner.jpg), [cesar-02-terminal-contenedores.jpg](evidencias/pe-u2/postman-cesar-20261211/cesar-02-terminal-contenedores.jpg), su [README](evidencias/pe-u2/postman-cesar-20261211/README.md) y [SHA256SUMS](evidencias/pe-u2/postman-cesar-20261211/SHA256SUMS) actualizados con las capturas limpias.

### 12 de diciembre de 2026 — Jordan Loor: integración documental

Se incorporaron los registros y evidencias publicados por César, conservando su autoría. Se mantuvieron las dos referencias complementarias y sus citas en el informe.

Se incorporaron las capturas nuevas de César con sus hashes originales y se actualizó el informe a la corrida de 13 aserciones aprobadas en 3,489 s. La tabla de aportes conserva los commits de las referencias de Washington y de las capturas de César, sin duplicar las entradas bibliográficas.

Se incorporó al README el enlace del video de demostración de PE-U2 proporcionado por Jordan, separado del video histórico de E2. YouTube mostró una duración de 5 minutos y 39 segundos.

## GA-TL-04 FORM — Equipo ALM

### 25 de diciembre de 2026 — Washington Apunte: consultas y fragmentación de inscripciones

**Actividad realizada:** Subí la carátula y preparé la estructura LaTeX en `docs/tl04` y la sección del taller en el `README.md`. Luego redacté las consultas y escrituras de inscripciones con su ajuste de formato, diseñé la fragmentación con sus pruebas y referencia, y agregué mi declaración de uso de IA junto con mi fila en la tabla de aportes.

**Decisión tomada:** Elegí fragmentación horizontal por `evento_id`, separando `IN1` para impares e `IN2` para pares. Con ese criterio, 124 de las 184 ops/min van a un solo fragmento y la restricción `UNIQUE(evento_id, usuario_id)` se comprueba dentro del mismo fragmento. Como puntos en contra, `IC1` tiene que buscar en los dos fragmentos y un evento muy grande concentra la carga en un solo nodo.

**Resultado:** Quedó integrado en `main` mi avance de ese día mediante los PR #85 al #89: carátula, estructura en `docs/tl04` y `README.md` (PR #85), consultas y escrituras de inscripciones con ajuste de formato (PR #86), fragmentación con pruebas y referencia (PR #87), declaración de IA (PR #88) y mi fila en la tabla de aportes (PR #89).