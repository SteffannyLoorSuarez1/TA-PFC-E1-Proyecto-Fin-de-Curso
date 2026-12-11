# Servicio de eventos - PE-U2

La referencia de esta practica es `../../docs/api/openapi.yaml`, FORM-TL-03 del equipo ALM v1.0.0. `../../api/openapi.yaml` se conserva como contrato historico de E2.

## Base de seguridad y persistencia

`ValidadorJwt` verifica firma HS256, expiracion, UUID del usuario y rol del token de acceso emitido por servicio-usuarios. No acepta tokens de refresco. `FiltroJwtServicio` obtiene la identidad de esa firma, expone `Principal` a los controladores y exige DOCENTE para borradores/propuestas y COORDINADOR para la modificacion de eventos/resolucion de propuestas. Las cabeceras X-Usuario-* no sustituyen un JWT. Los errores de autenticacion/autorizacion usan Problem Details.

El GET de la coleccion es publico en FORM-TL-03. El detalle de eventos aprobados y la ruta de prueba se mantienen accesibles dentro del servicio como en E2, para conservar el consumidor servicio-consulta; no exponen borradores. El Gateway permite sin JWT únicamente GET /api/v1/eventos; POST, PUT y el detalle conservan su protección.

La migracion V3 agrega tipos_evento, lugares y borradores sin modificar V1 ni los datos de E2. Borrador conserva propietario UUID, clave de idempotencia por propietario, hash de la solicitud y fecha de creacion. Los indices y restricciones impiden claves duplicadas, horarios invertidos y referencias inexistentes. V3 no carga datos de catálogo; V10 incorpora los tipos y lugares iniciales integrados por Washington. Los eventos ficticios de las pruebas nuevas solo se insertan en PostgreSQL temporal de Testcontainers. La coherencia entre aforo y tipo de lugar corresponde a la validacion del endpoint que los utilice.

La entidad y el repositorio son infraestructura comun; no equivalen a implementar los POST/PUT del equipo. `BasePeU2Tests` utiliza controladores exclusivos del contexto de prueba para comprobar la seguridad, no para presentar esos endpoints como implementados.

La configuracion requiere JWT_SECRETO de al menos 32 bytes en el entorno local; el Compose principal y el aislado la inyectan al servicio. No hay valor predeterminado de despliegue en el codigo.

## Pruebas de esta base

Con JDK 21 y Docker activo, ejecutar desde esta carpeta `./mvnw.cmd -B test` (Windows). Testcontainers crea PostgreSQL temporal. La suite comprueba JWT, roles, suplantacion, persistencia/idempotencia y regresiones de E2. Las pruebas historicas de consultas se ejecutan sin el filtro para aislar esa logica; las pruebas nuevas de seguridad lo ejecutan habilitado. Las claves de prueba son fixtures sinteticos y no son las de .env.

## Listado público de PE-U2

`GET /api/v1/eventos?pagina=1&tamano=10&fecha=2026-12-15` recibe `pagina` desde 1,
`tamano` entre 1 y 50 y una `fecha` opcional AAAA-MM-DD. Omisión de los dos primeros
parámetros: página 1 de tamaño 10. El filtro comprende el día local de Ecuador
(America/Guayaquil). Se ordena por inicio y luego por id para desempatar.

La respuesta contiene `eventos`, `pagina`, `tamano`, `totalElementos` y `totalPaginas`.
Cada evento usa los campos de `EventoRespuesta` del contrato grupal, con horas HH:mm.
Solo se listan registros PUBLICADO. Sin coincidencias o fuera del total se responde
200 con una lista vacía. Paginación o fecha inválida produce 400 application/problem+json,
con tipo solicitud-invalida e identificación del campo.

V11 agrega propuesta_id, tipo_evento_id, lugar_id, responsable_correo,
fecha_publicacion y fecha_actualizacion. Conserva los datos y migraciones anteriores,
sin convertir APROBADO en PUBLICADO ni inventar vínculos de propuestas o catálogos.
El título se conserva en nombre, y la fecha/hora se obtiene de fecha_inicio/fecha_fin
en Ecuador. El aforo admite null para los espacios abiertos del contrato. Los nuevos
campos de publicación son obligatorios para una fila PUBLICADO; los catálogos tienen
claves foráneas. El detalle histórico de E2 mantiene su representación anterior.

Desde la raíz: `src\servicio-eventos\mvnw.cmd -B -f src/servicio-eventos/pom.xml test`
y `gateway\mvnw.cmd -B -f gateway/pom.xml test`. Se requiere JDK 21 y Docker activo.
`ListadoEventosPeU2Tests` crea publicaciones ficticias en PostgreSQL temporal y comprueba
paginación, esquema, filtro local, lista vacía y errores. Los registros históricos de E2
no se utilizan como publicaciones de FORM-TL-03.

## Registro de la implementacion previa E2

El contenido que sigue describe el incremento anterior; sus contrato, resultados y autorias corresponden a E2.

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
