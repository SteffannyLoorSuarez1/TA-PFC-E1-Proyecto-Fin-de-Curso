# SREI — Sistema de Registro de Eventos Interculturales

Repositorio del Proyecto Fin de Curso (PFC) de Aplicaciones Distribuidas.
Actividad actual: **GA-TL-04 FORM — Fragmentación y replicación**. Los materiales de GA-SUM-03 / PE-U2, TA-PFC-E1 y TA-PFC-E2 se conservan como antecedentes.

## GA-TL-04 FORM — Fragmentación y replicación

Esta sección corresponde al taller grupal del Equipo ALM sobre la fragmentación y replicación de la base de datos del SREI. El archivo principal en LaTeX es [`docs/tl04/tl04.tex`](docs/tl04/tl04.tex), el PDF generado es [`docs/tl04/tl04.pdf`](docs/tl04/tl04.pdf) y la carátula para el SGA se encuentra en [`docs/tl04/caratula-tl04.pdf`](docs/tl04/caratula-tl04.pdf).

Para compilar el documento, ubicarse en `docs/tl04` y ejecutar en orden:

```powershell
pdflatex tl04.tex
biber tl04
pdflatex tl04.tex
pdflatex tl04.tex
```

## GA-SUM-03 / PE-U2 - trabajo local del equipo ALM

Esta sección corresponde a la práctica de la Semana 7. Conserva las secciones de E2 como registro de la entrega anterior; sus integrantes, video y mediciones no se presentan como evidencia nueva de PE-U2.

Equipo de esta actividad: Jordan Josué Loor Suárez, Washington Germán Apunte Pazmiño y César Abrahan Macías Vásquez. Cierre: 12 de diciembre de 2026 a las 23:59, Ecuador.

La referencia de PE-U2 es el [contrato grupal FORM-TL-03 v1.0.0](docs/api/openapi.yaml), procedente de [PFC-SREI-API-ALM, commit ad337d7](https://github.com/Washinton-Apunte/PFC-SREI-API-ALM/commit/ad337d724f0a38d08d24c791b2275e51840d4acb). Incluye GET /api/v1/eventos, POST /api/v1/borradores y PUT /api/v1/eventos/{id}. Los contratos de E2 y GA-TL-04 se conservan como antecedentes, con su procedencia separada.

### Video de PE-U2

[Ver el video de demostración de PE-U2](https://youtu.be/FdvOIsmHzqY).

Duración indicada por YouTube: 5 minutos y 39 segundos. El video histórico de TA-PFC-E2 se conserva en su apartado de antecedentes.

### Configuración local y monitoreo

1. Instalar y abrir Docker Desktop con motor de contenedores Linux.
2. Copiar `.env.example` a `.env` y sustituir las claves de ejemplo por valores locales. No publicar `.env` ni tokens. El secreto JWT debe tener al menos 32 bytes.
3. Validar la estructura con `docker compose --env-file .env config --quiet`.
4. Ejecutar `docker compose up --build -d` y comprobar `docker compose ps`.
5. Acceder al Gateway en `http://localhost:8000` y a Portainer en `https://localhost:9443`, salvo cambio de puertos en `.env`.

El Compose incorpora Portainer CE 2.39.4 con volumen propio y publica su interfaz solo en loopback. No publica el puerto 8000 de Portainer, que es opcional para agentes Edge y colisionaría con el Gateway. Portainer accede al socket Docker y puede administrar el motor local; no exponer su interfaz a la red. Su cuenta y el token de configuración inicial se gestionan localmente, fuera del repositorio. La interfaz usa inicialmente un certificado autofirmado; la configuración del acceso y la evidencia personal corresponden al integrante que realice la prueba.

Configuración basada en la [guía oficial para WSL/Docker Desktop](https://docs.portainer.io/start/install-ce/server/docker/wsl) y la [versión 2.39.4 LTS](https://github.com/portainer/portainer/releases/tag/2.39.4). No se añade un healthcheck con comandos supuestos a la imagen de Portainer: su disponibilidad se comprobará desde su interfaz/API y registros al ejecutarla.

### Experimento B1

El proyecto Compose de PE-U2 se llama `srei-pe-u2-alm` y conserva sus volúmenes separados de E2 (`srei`). En esta máquina, `.env` usa los puertos 18000 y 19443 para evitar colisiones; los valores portables de `.env.example` siguen siendo 8000 y 9443. Usar los valores de su `.env` al probar HTTP.

B1 dispone de dos Dockerfiles experimentales, un healthcheck Java común, el ejecutor `experimentos/b1_imagenes.py` y el análisis `analysis/analizar_b1.py`. El procedimiento, las condiciones y los comandos están en [B1_PROTOCOLO.md](experimentos/B1_PROTOCOLO.md). Los ensayos de validación van en `.ensayos/` y no acreditan las repeticiones ni la evidencia personal exigidas.

### Recuperación y datos originales

B2 cuenta con una [sesión definitiva de cinco repeticiones](data/b2-jordan-20261211-02/), su CSV original sellado y [tablas y gráficas generadas](analysis/resultados-b2-jordan-20261211/). La [sección LaTeX de resultados](docs/secciones/pe-u2-b2-resultados.tex) se puede compilar por separado con [docs/pe-u2-b2.tex](docs/pe-u2-b2.tex). Las [capturas personales](evidencias/pe-u2/b2-capturas-20261211-01/) corresponden a un ensayo separado con pausas manuales.

Tras completar y revisar una sesión, ejecutar `python experimentos/sellar_csv.py data/<sesion>` para generar su manifiesto SHA256SUMS. El programa exige CSV y un manifiesto nuevo. Los hashes permiten detectar cambios respecto de ese manifiesto; no prueban por sí solos la autenticidad de los datos.

### Nginx y experimento B3

El Gateway dirige eventos a `balanceador-eventos:8088`, Nginx 1.30.9, con DNS dinámico de Docker. La configuración está en [nginx/eventos.conf](nginx/eventos.conf). Nginx no publica otro puerto en el host. El chequeo de Nginx verifica el proxy; la disponibilidad de la API se comprueba por HTTP.

B3 se ejecutó en el equipo de Jordan con Locust 2.48.0: [seis CSV originales](data/b3-jordan-20261211-01/) y [análisis reproducible](analysis/resultados-b3-jordan-20261211/). Cada CSV contiene 500 solicitudes, 20 clientes y 25 solicitudes por cliente. Tres repeticiones por escenario, orden 1–3, 3–1 y 1–3. El protocolo previo y su hipótesis se conservan en la instantánea `fuentes/` de la sesión. El total registra 3000 solicitudes y cero errores. El rendimiento medio es 146,57 solicitudes/s con una réplica y 136,85 con tres; estos datos no respaldan la mejora planteada.

Desde la raíz, con Python 3.12 y Docker Desktop:
```powershell
python -m venv .ensayos/venv-b3
.\.ensayos\venv-b3\Scripts\python.exe -m pip install -r experimentos/requirements-b3.txt
docker compose -p srei-pe-u2-alm build servicio-eventos
```

Un ensayo utiliza una carpeta nueva:
```powershell
.\.ensayos\venv-b3\Scripts\python.exe experimentos/b3_escalado.py --ensayo --salida .ensayos/b3-ensayo-nuevo
```

Una nueva sesión definitiva, con el equipo conectado a corriente y sin ejecutar otros experimentos:
```powershell
.\.ensayos\venv-b3\Scripts\python.exe experimentos/b3_escalado.py --base-url http://127.0.0.1:18000 --salida data/b3-nueva-sesion
python experimentos/sellar_csv.py data/b3-nueva-sesion
python -m pip install -r analysis/requirements.txt
python analysis/analizar_b3.py data/b3-nueva-sesion --salida analysis/resultados-b3-nueva-sesion
```

El puerto debe coincidir con `.env` (8000 o 18000). El ejecutor controla exclusivamente `srei-pe-u2-alm`, espera réplicas saludables, conserva estabilización y calentamiento y restaura una réplica al finalizar. No elimina volúmenes. `COMPLETADO.txt` distingue una sesión terminada de una ejecución interrumpida. El p95 utiliza rango más próximo y las DE del resumen se calculan entre ejecuciones. Los ejemplos crean salidas nuevas sin modificar la sesión conservada.

### PUT y colección Postman

El PUT de César utiliza la misma entidad `Evento` y la tabla `eventos` que el GET. V11 corresponde a la ampliación compartida; V12 incorpora un evento publicado sintético con id 3 en el perfil `poc`. Las pruebas corregidas de servicio-eventos suman 45 casos satisfactorios.

Importar [colección](docs/api/srei-eventos.postman_collection.json) y [entorno](docs/api/srei-local.postman_environment.json); ajustar `baseUrl` al Gateway local, `eventoId` al recurso de prueba y proporcionar los JWT de DOCENTE y COORDINADOR únicamente en el entorno local. Los valores publicados de tokens permanecen vacíos. El flujo contrasta la respuesta del PUT con un GET posterior; las aserciones tienen comprobaciones con respuestas simuladas, separadas de una ejecución de la colección contra los contenedores.

La corrida real del Postman Runner contra los 9 contenedores está registrada en [evidencias/pe-u2/postman-cesar-20261211/](evidencias/pe-u2/postman-cesar-20261211/) (5 peticiones y 13 de 13 aserciones aprobadas). En la captura de terminal de esa ejecución aparece el usuario de Windows `macias\klaus` (equipo `Macias`), correspondiente a César Abrahan Macías Vásquez.

### Informe grupal de PE-U2

Archivo principal: [docs/pe-u2.tex](docs/pe-u2.tex). PDF compilado: [docs/pe-u2.pdf](docs/pe-u2.pdf). La portada identifica al equipo ALM y sus roles. El documento incorpora los resultados de B1, B2 y B3, la metodología y la correspondencia con FORM-TL-03, conservando la procedencia de cada aporte. Los módulos de la actividad se integran desde `docs/secciones/pe-u2-*.tex`; E2 conserva `docs/main.tex`.

Compilador: pdfLaTeX; bibliografía IEEE con biblatex y Biber. Dependencias: babel en español, inputenc, fontenc, lmodern, microtype, geometry, graphicx, booktabs, longtable, tabularx, array, csquotes, xurl, hyperref, TikZ (positioning, arrows.meta y babel) y biblatex con el estilo biblatex-ieee. Compilar desde `docs/`. Con las fuentes, figuras y bibliografía de esta versión:

```powershell
Set-Location docs
pdflatex --interaction=nonstopmode --halt-on-error pe-u2.tex
biber pe-u2
pdflatex --interaction=nonstopmode --halt-on-error pe-u2.tex
pdflatex --interaction=nonstopmode --halt-on-error pe-u2.tex
Set-Location ..
```

La bibliografía específica está en `docs/pe-u2.bib` y su verificación en `docs/fuentes/pe-u2-referencias-jordan/`. El documento de B2 puede seguir compilándose por separado.

### Carátula de PE-U2 para el SGA

El documento identificativo de esta actividad es [docs/caratula-pe-u2.pdf](docs/caratula-pe-u2.pdf), de una página, con fuente [docs/caratula-pe-u2.tex](docs/caratula-pe-u2.tex). Identifica al equipo ALM, paralelo B, y contiene la URL completa del repositorio. Para el SGA se utiliza esa carátula; el informe técnico y sus evidencias se conservan en el repositorio.

Compilar desde la carpeta docs con pdfLaTeX:

```powershell
pdflatex --interaction=nonstopmode --halt-on-error caratula-pe-u2.tex
```

### Reproducir el análisis de B2

Desde la raíz del repositorio, con Python y las dependencias de `analysis/requirements.txt`:

```powershell
python -m pip install -r analysis/requirements.txt
python analysis/analizar_b2.py data/b2-jordan-20261211-02 --salida analysis/b2-reproducido
Set-Location docs
pdflatex -interaction=nonstopmode -halt-on-error pe-u2-b2.tex
pdflatex -interaction=nonstopmode -halt-on-error pe-u2-b2.tex
Set-Location ..
```

El directorio de salida del análisis debe ser nuevo. Compilador: pdfLaTeX (MiKTeX o TeX Live), con babel en español, inputenc, fontenc, lmodern, microtype, geometry, graphicx, booktabs, xurl e hyperref. Archivo principal de esta sección: `docs/pe-u2-b2.tex`. PDF: `docs/pe-u2-b2.pdf`. Este documento presenta B2; el informe histórico de E2 conserva su archivo principal `docs/main.tex`.

El analizador de César Macías se conserva sin cambios desde el [commit 1afaa8b](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/1afaa8b48b61609e651ac5fac189f8822b5c3ada). Su procedencia y versión utilizada se registran junto a los resultados.

## GA-TL-04 — Taller OpenAPI: procedencia y transferencia

El taller individual de Jordan Josue Loor Suárez se preparó inicialmente en
[GA-TL-04-SREI](https://github.com/jloors13/GA-TL-04-SREI).
Los entregables de la versión **0.2.0** se copian a este repositorio del PFC
para ubicarlos en las carpetas indicadas en la consigna. Esta transferencia
conserva el contenido del contrato, Postman, documento técnico y captura.

El trabajo previo puede verificarse en los commits originales:

- [a6e1a81 — Inicio del contrato, 3 de diciembre de 2026](https://github.com/jloors13/GA-TL-04-SREI/commit/a6e1a81cd54e48b570d11148fba1b7117b369598).
- [25a5cc8 — Contrato, Postman, documentos y evidencia, 4 de diciembre de 2026](https://github.com/jloors13/GA-TL-04-SREI/commit/25a5cc8ed99060a73142b05e33681f7d38f0fcd4).

Estos enlaces identifican la preparación individual y permiten consultar
sus fechas y autoría en el repositorio de origen. La posterior incorporación
al PFC se registra como transferencia documental.

- [Contrato del taller](individual/jordan-loor/ga-tl-04-api/openapi.yaml).
- [Colección Postman](individual/jordan-loor/ga-tl-04-api/SREI.postman_collection.json) y
  [entorno](individual/jordan-loor/ga-tl-04-api/SREI.postman_environment.json).
- [Captura de Swagger con fecha y hora](individual/jordan-loor/ga-tl-04-api/validacion-swagger.png).
- [Documento técnico de dos páginas](docs/ga-tl-04.pdf) y
  [fuente LaTeX](docs/ga-tl-04.tex).
- [Carátula SGA con enlace al PFC](docs/caratula-ga-tl-04.pdf).
- [Detalle y verificación de procedencia](individual/jordan-loor/ga-tl-04-api/README.md).

La transferencia se integró mediante el [PR #22](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/22)
el 4 de diciembre de 2026 a las 23:28:19 (Ecuador), con el commit
[`9b6f611`](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/9b6f61195d082065e907d2815061558e706e5ad2).
`individual/jordan-loor/ga-tl-04-api/openapi.yaml` conserva el taller 0.2.0 y su evidencia original;
`api/openapi.yaml` contiene la evolución para E2. Sus diferencias y el orden
de compilación del informe del taller se explican en [individual/jordan-loor/ga-tl-04-api/README.md](individual/jordan-loor/ga-tl-04-api/README.md).

## Antecedente TA-PFC-E2: datos de la entrega

| Campo | Detalle |
|---|---|
| Universidad | Universidad Técnica Estatal de Quevedo (UTEQ) |
| Facultad | Ciencias de la Computación |
| Carrera | Software |
| Asignatura | Aplicaciones Distribuidas (ISR-701) |
| Docente | Ing. Gleiston Cicerón Guerrero Ulloa, PhD |
| Periodo académico | SPA 2026–2027 |
| Nivel y paralelo | Séptimo nivel, paralelo B |
| Grupo | ALL |
| Entrega | Entrega 2 (E2) |
| Fecha límite de entrega | Domingo 6 de diciembre de 2026 |

## Video de TA-PFC-E2 (antecedente)

Enlace al video de demostración grupal: https://youtu.be/SPJTGmE4I7s

## Cómo ejecutar la PoC (Docker Compose)

### Requisitos

- **Docker Desktop** con Docker Compose (`docker compose`).
- Puerto `8000` libre.
- Conexión a Internet en el primer arranque. Docker compila los proyectos dentro de los contenedores, así que solo necesitas Docker Desktop.

### Preparar el entorno

Desde la raíz del repositorio, copia `.env.example` a `.env`:

- En **PowerShell**:

```powershell
Copy-Item .env.example .env
```

- En **Linux o macOS**:

```bash
cp .env.example .env
```

Los valores de ejemplo de `.env.example` (`JWT_SECRETO`, `USUARIOS_DB_*`, `EVENTOS_DB_*` y `CONSULTA_DB_*`) sirven para arrancar en local sin cambios. El archivo `.env` queda ignorado por Git y nunca se sube al repositorio.

### Levantar el ecosistema

```powershell
docker compose up --build -d
```

En las mediciones tomadas en mi equipo, el primer arranque sin caché tarda unos 2 minutos (~104 s de construcción y ~28 s de arranque), y los siguientes toman menos de 30 segundos (estos tiempos pueden variar según el computador donde se ejecute).

### Comprobar que está sano

```powershell
docker compose ps
```

Deben verse **7 servicios** activos: `db-consulta`, `db-eventos`, `db-usuarios`, `gateway`, `servicio-consulta`, `servicio-eventos` y `servicio-usuarios`, todos en estado `healthy`. Solo `gateway` publica el puerto `8000` hacia afuera; los demás quedan en redes internas aisladas (`red-servicios`, `red-usuarios`, `red-eventos` y `red-consulta`):

```text
SERVICE             STATUS                    PORTS
db-consulta         Up 39 minutes (healthy)   5432/tcp
db-eventos          Up 39 minutes (healthy)   5432/tcp
db-usuarios         Up 39 minutes (healthy)   5432/tcp
gateway             Up 39 minutes (healthy)   0.0.0.0:8000->8000/tcp, [::]:8000->8000/tcp
servicio-consulta   Up 39 minutes (healthy)   8081/tcp
servicio-eventos    Up 33 minutes (healthy)   8080/tcp
servicio-usuarios   Up 39 minutes (healthy)   8082/tcp
```

#### Probar el flujo

Con los contenedores levantados, puedes probar todo el flujo desde PowerShell usando el Gateway en `http://localhost:8000`:

1. **Registrar un usuario** (`POST /api/v1/auth/registro`): envía `cedula` (10 dígitos), `nombres`, `apellidos`, `correo` y `clave` (entre 8 y 72 caracteres). Responde `201 Created` con el usuario creado y rol `ASISTENTE`:

```powershell
$registro = @{
    cedula = "0912345678"
    nombres = "Ana"
    apellidos = "Perez"
    correo = "ana.perez@uteq.edu.ec"
    clave = "ClaveSegura123"
} | ConvertTo-Json

Invoke-RestMethod -Method Post -Uri "http://localhost:8000/api/v1/auth/registro" -ContentType "application/json" -Body $registro
```

Si ejecutas este registro dos veces con la misma cédula o correo, devolverá `409 Conflict` porque el usuario ya quedó guardado en la base de datos.

2. **Iniciar sesión** (`POST /api/v1/auth/login`): envía `correo` y `clave`. Responde `200 OK` con `tokenAcceso`, `tokenRefresco`, `tipo` y `expiraEn`, y guarda el token de acceso en `$token`:

```powershell
$login = @{
    correo = "ana.perez@uteq.edu.ec"
    clave = "ClaveSegura123"
} | ConvertTo-Json

$respuesta = Invoke-RestMethod -Method Post -Uri "http://localhost:8000/api/v1/auth/login" -ContentType "application/json" -Body $login
$respuesta
$token = $respuesta.tokenAcceso
```

3. **Consultar eventos con token** (`GET /api/v1/eventos`): envía la cabecera `Authorization: Bearer $token`. Responde `200 OK` con los 3 eventos ficticios cargados por el perfil `poc`:

```powershell
curl.exe -i -H "Authorization: Bearer $token" http://localhost:8000/api/v1/eventos
```

4. **Consultar eventos sin token** (`GET /api/v1/eventos`): ejecuta la misma petición sin cabecera `Authorization`. Debe responder `401 Unauthorized` en formato `application/problem+json`:

```powershell
curl.exe -i http://localhost:8000/api/v1/eventos
```

5. **Probar consulta entre servicios** (`GET /api/consultas/evento/{id}`): envía `Authorization: Bearer $token` para comprobar la comunicación entre `servicio-consulta` y `servicio-eventos` pasando por el Gateway. Devuelve `200 OK` con el JSON del evento `101` (`"Encuentro de saberes interculturales"`):

```powershell
curl.exe -i -H "Authorization: Bearer $token" http://localhost:8000/api/consultas/evento/101
```

> **Vigencia del token:** `tokenAcceso` dura 15 minutos (`900` segundos). Si se vence durante tus pruebas, repite el paso 2 (login) para obtener uno nuevo.

### Apagar el sistema

- Detener los contenedores conservando los datos:

```powershell
docker compose down
```

- Detener los contenedores y borrar también los volúmenes de datos:

```powershell
docker compose down -v
```

## Equipo

| Integrante | Rol | Nombre que aparece en los commits |
|---|---|---|
| Washington Germán Apunte Pazmiño | Arquitecto y Responsable de Calidad | `Washinton-Apunte` |
| Jordan Josue Loor Suárez | Responsable de Requisitos y Documentación | `jloors13` |
| Steffanny del Rocío Loor Suárez | Líder de Desarrollo | `STEFFANNY DEL ROCIO LOOR SUAREZ` |

## Descripción

El Sistema de Registro de Eventos Interculturales (SREI) está orientado al registro, consulta y gestión de eventos interculturales. El SREI original era una aplicación web en capas; en este proyecto se reorganizó como un sistema distribuido basado en microservicios.

Para la Entrega 2 (E2) se implementó y levantó en Docker Compose el ecosistema funcional detrás de un API Gateway:

- **`gateway`** (puerto publicado `8000`): única puerta de entrada al sistema; valida firma y vigencia de tokens JWT HS256, limpia y propaga cabeceras de usuario (`X-Usuario-Id`, `X-Usuario-Rol`), aplica timeouts (`500 ms` de conexión y `1800 ms` de respuesta), reintento en `GET` ante fallo de conexión, circuit breaker por ruta (`TimeLimiter` de `2 s`) y respuestas de error en `application/problem+json`.
- **`servicio-usuarios`** (puerto interno `8082`): gestiona registro público (rol `ASISTENTE`), inicio de sesión y refresco de tokens JWT con contraseñas encriptadas mediante BCrypt, conectado a su base PostgreSQL propia (`db-usuarios`) con migraciones Flyway.
- **`servicio-eventos`** (puerto interno `8080`): gestiona la consulta de eventos aprobados, conectado a su base PostgreSQL propia (`db-eventos`) con migraciones Flyway y perfil `poc` (3 eventos de prueba precargados).
- **`servicio-consulta`** (puerto interno `8081`): expone `GET /api/consultas/evento/{id}` comunicándose por REST/HTTP con `servicio-eventos` (`INT-01`, respondiendo en JSON en el 200 y en `application/problem+json` en los errores 400, 404 y 503), y cuenta con su base PostgreSQL propia (`db-consulta`) con migración Flyway para la tabla `inscripciones`.
- **Contrato REST**: documentado en OpenAPI `3.0.3` versión `2.3.0` en [`api/openapi.yaml`](api/openapi.yaml).

## Arquitectura

La arquitectura distribuida sigue las decisiones registradas en [`ADR-001`](docs/adr/ADR-001-estilo.md), [`ADR-002`](docs/adr/ADR-002-comunicacion.md), [`ADR-003`](docs/adr/ADR-003-descomposicion.md) y [`ADR-005`](docs/adr/ADR-005-contenerizacion.md): tres microservicios Spring Boot (Java 21) detrás de un API Gateway, aplicando el patrón *database-per-service* en `servicio-eventos`, `servicio-usuarios` y `servicio-consulta`.

La orquestación completa en [`docker-compose.yml`](docker-compose.yml) despliega 7 contenedores separados en redes internas aisladas (`red-publica`, `red-servicios`, `red-eventos`, `red-usuarios` y `red-consulta`) con volúmenes independientes (`datos-eventos`, `datos-usuarios` y `datos-consulta`), exponiendo únicamente el puerto `8000` del Gateway hacia el host.

| Contenedor | Puerto | Qué hace | Estado en E2 |
|---|---|---|---|
| `gateway` | `8000` (publicado al host) | Punto único de entrada, validación JWT HS256, enrutamiento, timeouts, circuit breaker y fallback | Implementado |
| `servicio-usuarios` | `8082` (interno) | Registro, login, refresh y emisión de JWT | Implementado |
| `servicio-eventos` | `8080` (interno) | Consulta de eventos aprobados y proveedor de `INT-01` (perfil `poc`) | Implementado |
| `servicio-consulta` | `8081` (interno) | Consulta integrada hacia `servicio-eventos` (`GET /api/consultas/evento/{id}`) y base de inscripciones con Flyway | Implementado |
| `db-usuarios` | `5432` (interno) | Base PostgreSQL 18 exclusiva de `servicio-usuarios` | Implementado |
| `db-eventos` | `5432` (interno) | Base PostgreSQL 18 exclusiva de `servicio-eventos` | Implementado |
| `db-consulta` | `5432` (interno) | Base PostgreSQL 18 exclusiva de `servicio-consulta` | Implementado |
| Aplicación web (Angular 21) | — | Interfaz gráfica para los usuarios | Prevista (`INT-04` a `INT-06`) |
| Servicio de IA externo | — | Generación de imágenes | Previsto (`INT-03`) |

Los diagramas C4 están en `docs/diagramas/`: [contexto](docs/diagramas/c4-contexto.pdf) (nivel 1), [contenedores](docs/diagramas/c4-contenedores.pdf) (nivel 2) y [componentes de FORM-TL-02](docs/diagramas/c4-componentes.pdf) (vista general y tres vistas de nivel 3; [editable de cuatro páginas](docs/diagramas/c4-componentes.drawio)). El diseño de componentes v1.3 conserva funciones previstas, como IA, adjuntos, INT-02 y límite de solicitudes, que no están implementadas en la PoC. El informe distingue ese diseño del despliegue de E2. La [procedencia y los hashes](docs/fuentes/procedencia-c4-componentes-FORM-TL-02.json) identifican los originales.

### Integraciones

| ID / Flujo | Origen → destino | Protocolo | Estado en E2 |
|---|---|---|---|
| Autenticación | Cliente → `gateway` → `servicio-usuarios` (`POST /api/v1/auth/*`) | REST/HTTP | Implementado y probado |
| Consulta de eventos | Cliente → `gateway` → `servicio-eventos` (`GET /api/v1/eventos/**`) | REST/HTTP (JWT) | Implementado y probado |
| `INT-01` | `gateway` → `servicio-consulta` → `servicio-eventos` (`GET /api/consultas/evento/{id}`) | REST/HTTP síncrona (JWT) | Implementado y probado |
| `INT-07` | `servicio-eventos` → `db-eventos` | JDBC (PostgreSQL 18 + Flyway) | Implementado y probado |
| `INT-08` | `servicio-consulta` → `db-consulta` | JDBC (PostgreSQL 18 + Flyway) | Implementado y probado |
| `INT-09` | `servicio-usuarios` → `db-usuarios` | JDBC (PostgreSQL 18 + Flyway) | Implementado y probado |
| `INT-02` | `servicio-consulta` → `servicio-usuarios` | REST/HTTP | Previsto |
| `INT-03` | `servicio-eventos` → servicio de IA | HTTPS/REST | Previsto |
| `INT-04` a `INT-06` | Aplicación web (Angular 21) → microservicios (vía Gateway) | REST/HTTPS | Previsto |

El detalle de cada integración y de las decisiones arquitectónicas está en [`docs/main.pdf`](docs/main.pdf) y en `docs/adr/`.

## Servicios implementados

| Servicio | Carpeta | Puerto | Función |
|---|---|---|---|
| API Gateway | `gateway/` | `8000` (expuesto) | Puerta de entrada única, validación JWT HS256, circuit breaker y fallback en Problem Details. |
| Servicio de usuarios | `src/servicio-usuarios/` | `8082` (interno) | Registro, login, refresh de tokens JWT y persistencia de usuarios con BCrypt y Flyway. |
| Servicio de eventos | `src/servicio-eventos/` | `8080` (interno) | Consulta paginada de eventos aprobados, persistencia con Flyway y datos de prueba (`poc`). |
| Servicio de consulta | `src/servicio-consulta/` | `8081` (interno) | Expone `GET /api/consultas/evento/{id}` (`INT-01`) y gestiona el esquema `inscripciones` en `db-consulta` con Flyway. |

Todos los servicios usan Spring Boot `4.1.3` y Java `21`.

## Resultados de las pruebas de RNF

Se midieron los requisitos no funcionales y la resiliencia del sistema en contenedores Docker Compose levantados en mi equipo, enviando todas las peticiones a través del API Gateway (`http://localhost:8000`) con token JWT válido. Estos tiempos corresponden a las pruebas ejecutadas en mi equipo y pueden variar según el computador donde se levante el entorno. Las capturas completas están en `evidencias/ejecucion/`.

| Requisito / Prueba | Resultado medido en E2 (contenedores vía Gateway) | Estado | Evidencia |
|---|---|---|---|
| **RNF-01** Comportamiento temporal | 30 peticiones directas `GET` a `/api/consultas/evento/101`: 30/30 en HTTP `200`, promedio **`0.0201 s`** y máximo **`0.0399 s`** (umbral: máximo `1.0 s`) | Cumple | `washington-24` |
| RNF-02 Tolerancia a fallos | 5 de 5 respuestas bajo 2 s con `servicio-eventos` detenido (`504` en `1,8914 s` y `1,8146 s`; `503` en `1,2316 s`, `0,0183 s` y `0,0181 s`; la corrida solo registró código y tiempo, aunque en el código los errores se emiten en Problem Details). | Parcial: cumple el tiempo, pero solo 3/5 respuestas son 503 | `washington-25` |
| Pruebas con servicio pausado (`docker compose pause`) en `/api/consultas/evento/101` | Con `servicio-eventos` pausado (5 peticiones): `5 x 503` de `servicio-consulta` (`application/problem+json`) entre `1,016` y `1,158 s`. Con `servicio-consulta` pausado (5 peticiones): `3 x 504` de `1,812` a `1,814 s` y luego `2 x 503` inmediatos (`0,023` y `0,007 s`) por circuito abierto. | Por escenario: eventos pausado cumple 503 y tiempo; consulta pausado combina 504 y 503 | medición del 06/12/2026, ver ADR-003 sección 4.3 |
| **Resiliencia del Gateway** (`GET /api/v1/eventos`) | Con `servicio-eventos` detenido, las primeras llamadas tardan `~1.8 s` (`1.8079`–`1.8229 s`) y devuelven `504` (timeout); alguna devuelve `503` a `~0.47 s` (tiempo de conexión). Tras varias llamadas fallidas, cuando el circuit breaker se abre, responde `503` en `application/problem+json` entre `0.0061` y `0.0245 s` (`6` a `25 ms`). Al reiniciar el servicio, se recupera el `200` | Cumple | `washington-18`, `washington-19`, `washington-20` |

## Ejecución histórica del prototipo (Entrega 1)

> **Nota:** Esta sección corresponde únicamente al prototipo de la entrega anterior (E1) y ha sido reemplazada por el despliegue unificado con Docker Compose documentado arriba.

### Requisitos para ejecutar el prototipo

- Java 21 (JDK).
- Una terminal PowerShell en Windows.
- Conexión a Internet para descargar las dependencias de Maven durante la primera ejecución.
- Puertos 8080 y 8081 disponibles.

Cada servicio incluye Maven Wrapper (`mvnw.cmd`), por lo que no es necesario instalar Maven por separado.

### Ejecución en dos terminales

Los servicios debían ejecutarse en dos terminales diferentes.

#### 1. Iniciar el servicio de eventos

Desde la raíz del repositorio:

```powershell
cd src/servicio-eventos
.\mvnw.cmd spring-boot:run
```

El servicio debía iniciar en el puerto 8080.

#### 2. Iniciar el servicio de consulta

Abrir otra terminal y, desde la raíz del repositorio, ejecutar:

```powershell
cd src/servicio-consulta
.\mvnw.cmd spring-boot:run
```

El servicio debía iniciar en el puerto 8081.

Ambas terminales debían mantenerse abiertas mientras se realizaban las pruebas. En Linux o macOS se usaba `sh mvnw spring-boot:run` dentro de cada carpeta.

### Comprobación de funcionamiento (E1)

Abrir una tercera terminal PowerShell.

#### Consultar directamente al proveedor

```powershell
Invoke-RestMethod "http://localhost:8080/api/eventos/prueba" | ConvertTo-Json
```

La respuesta contiene un evento de prueba con los siguientes datos:

- ID: `1`
- Nombre: `Festival Intercultural de Prueba`
- Ubicación: `Quevedo`
- Estado: `PROGRAMADO`
- `datoPrueba`: `true`

#### Comprobar la comunicación entre servicios

```powershell
Invoke-RestMethod "http://localhost:8081/api/consultas/evento" | ConvertTo-Json
```

Respuesta esperada:

```json
{
  "servicio": "servicio-consulta",
  "mensaje": "Evento recibido del proveedor",
  "nombreEvento": "Festival Intercultural de Prueba",
  "estadoEvento": "PROGRAMADO",
  "datoPrueba": true
}
```

Esta segunda prueba permitía comprobar que el servicio de consulta obtenía información del servicio de eventos y la utilizaba para construir su respuesta.

### Solución de problemas (E1)

**`release version 21 not supported` al compilar.** Maven está usando un JDK anterior, por ejemplo Java 17 configurado en `JAVA_HOME`. En la terminal donde se va a iniciar el servicio, apuntar `JAVA_HOME` a un JDK 21 y comprobarlo:

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
```

El cambio solo vale para esa terminal, así que hay que repetirlo en cada terminal nueva.

**`Port 8080 was already in use`.** Quedó abierto un servicio de una ejecución anterior. Cerrar esa terminal, o buscar el proceso y detenerlo:

```powershell
Get-NetTCPConnection -LocalPort 8080 | Select-Object OwningProcess
Stop-Process -Id <PID>
```

## Estructura del repositorio

```text
.
├── README.md
├── BITACORA.md                     Bitácora del equipo
├── docker-compose.yml              Orquestación completa de la PoC (7 contenedores)
├── .env.example                    Plantilla de variables de entorno locales
├── api/
│   ├── openapi.yaml                Contrato REST OpenAPI 3.0.3 (v2.3.0)
│   └── README.md                   Resumen de rutas y validación del contrato
├── gateway/                        API Gateway Spring Cloud (puerto 8000)
├── docs/
│   ├── main.tex, main.pdf          Informe del proyecto (fuente LaTeX y PDF)
│   ├── secciones/                  Parte I de E1 en secciones/e1/ y archivos e2-*.tex de la Parte II
│   ├── adr/                        ADR-001 a ADR-005
│   ├── api/                        Copia archivada del taller GA-TL-04
│   ├── diagramas/                  Diagramas C4 en .drawio y .pdf
│   └── referencias/                Bibliografía BibTeX (estilo IEEE)
├── evidencias/
│   ├── levantamiento/entrevistas/  Grabaciones de entrevistas y validaciones
│   └── ejecucion/                  Capturas de ejecución y pruebas de E1 y E2
├── individual/washington-apunte/   Trabajo individual (GA-TL-03)
└── src/
    ├── servicio-usuarios/          Autenticación JWT y usuarios (puerto interno 8082)
    ├── servicio-eventos/           Eventos aprobados y proveedor INT-01 (puerto interno 8080)
    └── servicio-consulta/          Consumidor REST de eventos (puerto interno 8081)
```

## Informe

El informe del proyecto es [`docs/main.pdf`](docs/main.pdf), un documento acumulativo compuesto por la Parte I (E1) y la Parte II (E2) en `docs/secciones/`, y se complementa con las decisiones de arquitectura en `docs/adr/`:

- [`ADR-001`](docs/adr/ADR-001-estilo.md): estilo arquitectónico.
- [`ADR-002`](docs/adr/ADR-002-comunicacion.md): comunicación síncrona REST/HTTP entre servicios.
- [`ADR-003`](docs/adr/ADR-003-descomposicion.md): descomposición en tres microservicios detrás del API Gateway.
- [ADR-004](docs/adr/ADR-004-comunicacion-sincrona-asincrona.md): comunicación síncrona y asíncrona (RabbitMQ se mantiene como diseño; el 6 de diciembre el equipo decidió conservar la PoC de siete contenedores sin desplegar el broker).
- [`ADR-005`](docs/adr/ADR-005-contenerizacion.md): estrategia de contenerización con Docker Compose.

Para compilar el documento acumulativo se utiliza pdfLaTeX, archivo principal
`docs/main.tex`, y Biber para la bibliografía IEEE. Se requiere MiKTeX o TeX Live
con `babel` (español), `fontenc`, `lmodern`, `microtype`, `geometry`, `setspace`,
`graphicx`, `float`, `booktabs`, `longtable`, `array`, `tabularx`, `enumitem`,
`csquotes`, `etoolbox`, `xurl`, `hyperref`, `listings`, `biblatex`, `biblatex-ieee`
y `biber`. Desde la carpeta `docs/`:

```powershell
pdflatex -interaction=nonstopmode -halt-on-error main.tex
biber main
pdflatex -interaction=nonstopmode -halt-on-error main.tex
pdflatex -interaction=nonstopmode -halt-on-error main.tex
```

La Parte I conserva el análisis de E1, reorganizado según su guía. La Parte II
incorpora los archivos de E2 por apartado. Las secciones de otros responsables
se incluyen cuando están disponibles; el apartado de contrato está en
`docs/secciones/e2-04-contrato-api.tex`. No se reutilizan las capturas del taller
OpenAPI como evidencia de ejecución integrada de E2.

## Evidencias

- `evidencias/levantamiento/entrevistas/`: tres entrevistas grabadas (coordinadora de la carrera de Software, decano de la FCCDD y una docente de la Facultad de Ciencias de la Educación) y dos sesiones de validación de requisitos, con la coordinadora y con el decano. El README de esa carpeta lista cada archivo.
- `evidencias/ejecucion/`:
  - **Entrega 1 (E1)**: capturas `01` a `03`, `steffanny-01` a `steffanny-05` y `washington-01` a `washington-08` (arranque local del prototipo, prueba de `INT-01` y mediciones iniciales de RNF).
  - **Entrega 2 (E2)**: captura `washington-09` (servicios levantados en `docker compose ps`), capturas `washington-10`, `washington-12` y `washington-13` (pruebas del Gateway en local, antes de Docker: rechazo `401` sin token o con token inválido, timeout `504` ante servidor lento y apertura del circuit breaker), `washington-14` y `washington-15` (registro/login y validación del token), `washington-16` y `washington-17` (mediciones `RNF-01`/`RNF-02` sobre la ruta anterior `/api/consultas/evento` antes de integrar `db-consulta`), `washington-18` a `washington-22` (fallback y circuit breaker en contenedores, recuperación del servicio, validación previa del contrato OpenAPI y ejecución de pruebas automáticas), `washington-23` (ejecución de las 61 pruebas automáticas en los 4 proyectos, incluyendo `servicio-consulta` con Testcontainers), `washington-24` (`RNF-01` sobre `/api/consultas/evento/101`), `washington-25` (`RNF-02` sobre `/api/consultas/evento/101`) y `washington-26` (validación del contrato OpenAPI `v2.3.0`).

## Alcance actual

La Entrega 2 cuenta con el flujo integrado en contenedores Docker Compose a través del API Gateway: registro y autenticación con JWT HS256 (`servicio-usuarios` con PostgreSQL y Flyway), consulta paginada de eventos aprobados (`servicio-eventos` con PostgreSQL, Flyway y datos de prueba del perfil `poc`), consulta integrada `INT-01` (`servicio-consulta` con `GET /api/consultas/evento/{id}` y su base `db-consulta` con migración Flyway para `inscripciones`) y resiliencia en el Gateway (`401`, `503`, `504` y circuit breaker en Problem Details).

No están implementados en esta entrega: las operaciones de escritura (`POST`, `PUT`, `DELETE`) de borradores, el flujo de propuestas, los endpoints REST para crear y gestionar inscripciones y asistencias en `servicio-consulta`, la mensajería asíncrona con RabbitMQ (`ADR-004`) ni la interfaz web en Angular 21. Los datos actuales son de prueba y no corresponden a usuarios reales.

## Forma de trabajo con Git

Cada integrante trabaja en sus propias ramas (`washington/...`, `jordan/...`, `steffanny/...`). Los cambios llegan a `main` por pull request con *merge commit*, para que el historial conserve quién hizo cada commit.

## Trabajos individuales

La carpeta [individual/washington-apunte/](individual/washington-apunte/) contiene el trabajo individual de Washington German Apunte Pazmiño correspondiente al taller GA-TL-03 de diseño y documentación del API REST con OpenAPI 3.

## Uso de inteligencia artificial

El uso de herramientas de IA en cada parte del trabajo se declara en el informe (`docs/main.pdf`). En el aporte de Washington Germán Apunte Pazmiño, el diseño, la implementación, las pruebas, la auditoría técnica y la verificación de todo el trabajo (código, contrato OpenAPI, contenedores y mediciones) fueron realizados por el autor. Claude (Claude Sonnet 5.5) se uso para guiarlo paso a paso con los comandos de Git, revisar los borradores de los informes (`README.md`, `ADR-003` y secciones en LaTeX) frente a lo medido y al código existente (incluida la revisión de la causa del `504` por reintentos `5xx` en el filtro `Retry`), y revisar la ortografía y la gramática.

**Jordan Loor:** Se utilizó Codex, modelo GPT-6.1 Sol, para correcciones documentales y propuestas técnicas sobre contrato, trazabilidad, CAP/PACELC y mensajería. Jordan comprobó personalmente la validación de OpenAPI y la consulta autenticada al Gateway; el alcance completo del apoyo consta en el informe.
**Steffanny Loor**Utilicé ChatGPT (modelo GPT-6.2) como apoyo técnico para revisar configuraciones de despliegue, persistencia y pruebas automatizadas, así como para dar formato LaTeX a mis secciones del informe respetando lo que yo escribí para el mismo. La declaración detallada y su verificación se encuentran en el informe (`docs/main.pdf`).
