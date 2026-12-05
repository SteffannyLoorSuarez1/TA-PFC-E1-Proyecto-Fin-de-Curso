# Servicio de eventos - incremento J4

Implementa las consultas de E2 con Java 21, Spring Boot 4.1.3, PostgreSQL 18,
Spring Data JPA y Flyway. Solo consulta su propia base de datos.

| Ruta | Comportamiento |
| --- | --- |
| `GET /api/v1/eventos` | Página de eventos APROBADO; `page`, `size`, `sort`, `desde`, `hasta`. |
| `GET /api/v1/eventos/{id}` | Evento aprobado o 404 con Problem Details. |
| `GET /actuator/health` | Estado de la aplicación y conexión a la base. |
| `GET /api/eventos/prueba` | Compatibilidad temporal con el consumidor de E1. |

El contrato está en `../../api/openapi.yaml`. Los borradores, propuestas y
publicación de mensajes no se implementan en este incremento. Los datos de
ejemplo no corresponden a personas ni a eventos reales.

## Reglas implementadas

- `page` empieza en 0; `size` vale 10 por defecto y acepta 1 a 50.
- `sort` acepta `id,asc`, `id,desc`, `nombre,asc` y `nombre,desc`. Los empates
  por nombre se ordenan por id ascendente.
- `desde` y `hasta` son fechas RFC 3339 con zona. Filtran `fechaInicio` en
  `[desde,hasta)` antes de paginar y comparan instantes, aunque las zonas sean
  distintas. Un intervalo inválido recibe 400 con `errores[]`.
- Un resultado vacío o página fuera del total recibe 200 con `contenido: []`.
- Un id inexistente o no publicado recibe el mismo 404; no expone borradores.
- Los errores usan `application/problem+json`. No devuelven excepciones SQL
  ni credenciales. Los errores de acceso a datos reciben 503.
- El DTO no serializa la entidad JPA ni el indicador interno `dato_prueba`.

## Configuración de base de datos

Se usan los nombres de la `.env.example` de la rama de contenerización de
Steffanny: `EVENTOS_DB_HOST`, `EVENTOS_DB_PORT`, `EVENTOS_DB_NAME`,
`EVENTOS_DB_USER`, `EVENTOS_DB_PASSWORD`. Ninguna credencial tiene un valor
predeterminado en el código. Las variables se deben inyectar al proceso;
Spring Boot no carga automáticamente un archivo `.env` al ejecutar Maven.

Flyway crea la tabla con `V1__crear_eventos.sql`. Hibernate solo valida el
esquema (`ddl-auto=validate`). El perfil `poc` agrega una segunda migración con
cuatro registros ficticios marcados `dato_prueba=true`: tres aprobados y uno
en borrador. Sin ese perfil, una base nueva queda vacía. Usar una base o volumen
dedicado a la PoC; quitar el perfil no borra datos previamente cargados.

## Prueba aislada con Docker Compose

Desde esta carpeta:

```powershell
Copy-Item .env.example .env
# Completar EVENTOS_DB_USER y EVENTOS_DB_PASSWORD en .env, solo localmente.
docker compose -f compose.poc.yml up -d --build
docker compose -f compose.poc.yml ps
curl.exe -i http://localhost:8080/actuator/health
curl.exe -i "http://localhost:8080/api/v1/eventos?page=0&size=1"
curl.exe -i http://localhost:8080/api/v1/eventos/103
docker compose -f compose.poc.yml down
```

El puerto 8080 se publica solo en loopback para esta prueba aislada. El volumen
se conserva al ejecutar `down`. No usar credenciales reales de otros sistemas.

Este compose no reemplaza el compose global de Steffanny. En la integración
final se quita la publicación directa de eventos y las peticiones entran por
el Gateway en 8000. El Gateway valida JWT; este servicio de consulta todavía
no valida tokens por sí mismo. Su acceso debe restringirse a la red de servicios.
Por ello las llamadas directas anteriores no acreditan la prueba autenticada
de E2 ni validan los 401 del contrato.

## Pruebas automatizadas

Con Docker activo y JDK 21, desde esta carpeta:

```powershell
.\mvnw.cmd -B test
```

Testcontainers crea un PostgreSQL 18 temporal, inyecta las credenciales de
prueba y lo elimina al terminar. No necesita el `.env` local. Las pruebas
verifican Flyway, filtrado de aprobados, límites de fechas, desempate,
paginación vacía, validación de parámetros e ids, Problem Details, health y la
ruta de E1. Si Docker no está disponible, las pruebas fallan en lugar de
presentarse como aprobadas o saltarse silenciosamente.

El Dockerfile utiliza la plantilla multi-stage de Steffanny, con usuario sin
privilegios. Se añade healthcheck; las pruebas se ejecutan fuera del build
porque requieren Docker para PostgreSQL. `-DskipTests` en la imagen no es una
evidencia de pruebas satisfactorias.

## Comprobaciones de este incremento

- `mvnw.cmd -B verify`: 26 pruebas, sin fallos, errores ni pruebas omitidas;
  paquete JAR generado con JDK 21 y PostgreSQL 18 en Testcontainers.
- La imagen multi-stage se construyó y el compose aislado alcanzó estado
  saludable tanto en PostgreSQL como en servicio-eventos.
- Se comprobaron por HTTP el listado y detalle (200), un borrador no publicado
  (404), tamaño de página inválido (400) e id cero (400). Sus cuerpos reales se
  validaron contra los esquemas correspondientes de `api/openapi.yaml`.
- Con PostgreSQL detenido, el listado devolvió 503 con Problem Details y su
  cuerpo también validó contra el contrato.

Son pruebas locales del servicio, sin Gateway. No acreditan autenticación,
mensajería ni mediciones de RNF del sistema completo. El contrato actualizado
también pasó Redocly 2.87.0 sin errores, con las advertencias ya conocidas de
licencia ausente y servidor local.

## Asistencia de IA

Codex preparó la implementación y ejecutó las comprobaciones descritas en el
historial de este aporte. Jordan debe revisar el código y declarar esta
asistencia en el documento acumulativo. No se inventan sesiones de trabajo,
capturas, mediciones de RNF ni resultados a través del Gateway.

Referencia de configuración: [inicialización de bases de datos de Spring
Boot](https://docs.spring.io/spring-boot/how-to/data-initialization.html).
