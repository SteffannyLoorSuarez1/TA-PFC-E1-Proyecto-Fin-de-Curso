# Contrato REST de E2 - SREI

`api/openapi.yaml` (versión `2.3.0`) define el contrato REST integrado de la entrega 2 a través del API Gateway (`http://localhost:8000`). Incluye las operaciones de `servicio-usuarios` (autenticación pública con JWT), `servicio-eventos` (consulta de eventos aprobados y preparación de borradores) y `servicio-consulta` (consulta integrada `INT-01`). Ya están implementadas y probadas a través del Gateway las tres rutas de autenticación, `GET /api/v1/eventos`, `GET /api/v1/eventos/{id}` y `GET /api/consultas/evento/{id}`; quedan especificadas, sin implementar, las cuatro operaciones de borradores (`POST`, `GET`, `PUT` y `DELETE`). Las operaciones del flujo de propuestas todavía no están descritas en este contrato.

| Método | Ruta externa | Servicio | Seguridad | Uso |
| --- | --- | --- | --- | --- |
| POST | `/api/v1/auth/registro` | `servicio-usuarios` | Pública (`security: []`) | Registrar usuario con rol `ASISTENTE` y clave BCrypt. |
| POST | `/api/v1/auth/login` | `servicio-usuarios` | Pública (`security: []`) | Autenticar credenciales y emitir tokens de acceso (15 min) y refresco (7 días). |
| POST | `/api/v1/auth/refresh` | `servicio-usuarios` | Pública (`security: []`) | Renovar el token de acceso a partir del token de refresco válido. |
| GET | `/api/v1/eventos` | `servicio-eventos` | JWT Bearer | Eventos aprobados, paginación y filtro de fechas. |
| GET | `/api/v1/eventos/{id}` | `servicio-eventos` | JWT Bearer | Detalle de un evento aprobado. |
| POST | `/api/v1/borradores` | `servicio-eventos` | JWT Bearer | Crear un borrador, con clave de idempotencia. |
| GET | `/api/v1/borradores/{id}` | `servicio-eventos` | JWT Bearer | Consultar un borrador con autorización. |
| PUT | `/api/v1/borradores/{id}` | `servicio-eventos` | JWT Bearer | Reemplazar su contenido editable. |
| DELETE | `/api/v1/borradores/{id}` | `servicio-eventos` | JWT Bearer | Eliminar un borrador no enviado. |
| GET | `/api/consultas/evento/{id}` | `servicio-consulta` | JWT Bearer | Detalle de evento aprobado vía integración `INT-01` (implementado en la PoC, sin prefijo `/api/v1/`). |

## Reglas para implementar

Todas las operaciones anteriores entran por `http://localhost:8000`. Las rutas de `servicio-eventos` y `servicio-consulta` requieren JWT Bearer validado por el Gateway (firma HS256 y vigencia); para las operaciones de borradores, el contrato exige comprobar permisos y propiedad cuando se implementen. Las tres rutas de autenticación (`/api/v1/auth/registro`, `/api/v1/auth/login` y `/api/v1/auth/refresh`) declaran `security: []` para anular el `bearerAuth` global.

La paginación utiliza `page` desde 0, `size` predeterminado 10 y máximo 50, y
`sort=campo,asc|desc`. Se ordena por `id` o `nombre`; los empates por nombre
se resuelven por id ascendente. El objeto de respuesta propio contiene
`contenido`, `pagina`, `tamanio`, `totalElementos` y `totalPaginas`.

`desde` y `hasta` filtran `fechaInicio` en el intervalo `[desde,hasta)`, antes de
paginar. Ambos son opcionales y llevan zona horaria. Si se proporcionan los
dos, `hasta` debe ser posterior a `desde`. El servidor debe validar las relaciones
entre fechas; OpenAPI 3.0 no expresa por sí solo esa comparación entre campos.
Un listado vacío o una página fuera del total devuelve 200 con contenido vacío.
Un detalle inexistente o no publicado devuelve 404.

Los datos del evento usan `nombre` y `ubicacion`, conservando los nombres de la
base E2. Se amplían con descripción, fechas y aforo del taller de Jordan. El
calendario solo contiene eventos `APROBADO`; el `PROGRAMADO` del ejemplo de E1
no define el catálogo de estados de E2. `datoPrueba` tampoco se expone en v1.

Los errores utilizan `application/problem+json` con `type`, `title`, `status`,
`detail` e `instance`. Los 400 agregan `errores[]` con campo y mensaje. Se
documentan errores del servicio y del Gateway, incluidos 401, 429, 503 y 504.
El 429 sigue siendo comportamiento previsto si se incorpora el limitador.

POST conserva la regla de idempotencia del taller: una clave UUID por creación
lógica, vigente 24 horas por usuario y ruta; un reintento idéntico devuelve 200
sin duplicar, y un contenido distinto con la misma clave devuelve 409. La
creación inicial devuelve 201 y `Location`. PUT conserva metadatos e identidad
y reemplaza el contenido; DELETE devuelve 200 y un reintento 404. Estas reglas
todavía requieren implementación y pruebas con persistencia.

## Integración del taller y decisiones de adaptación

La fuente es el taller GA-TL-04 de Jordan, versión 0.2.0, commit
[`25a5cc8`](https://github.com/jloors13/GA-TL-04-SREI/commit/25a5cc8ed99060a73142b05e33681f7d38f0fcd4),
transferido a `docs/api/`. Se conserva esa copia y sus evidencias sin cambios.
La adaptación toma las reglas de E2 del reparto y del
[`ADR-003`](../docs/adr/ADR-003-descomposicion.md).

| Taller archivado | Contrato propuesto de E2 | Motivo |
| --- | --- | --- |
| Servidor de referencia 8080 | Gateway 8000 | Entrada única del ADR-003. |
| Calendario sin token | JWT en eventos, borradores y consulta; autenticación pública | Seguridad del contrato integrado de E2. |
| `pagina/limite`, desde 1 y máximo 100 | `page/size`, desde 0 y máximo 50 | Paginación acordada en E2. |
| `datos/limite/total` en la página | `contenido/tamanio/totalElementos` | Objeto propio definido en la base E2. |
| Orden fijo por fecha | `sort` por id o nombre | Conserva la base E2; se añaden filtros de fechas. |
| `titulo/lugar` | `nombre/ubicacion` | Unificar nombres en listado, detalle y borradores. |
| `/api/v1/eventos/borradores` | `/api/v1/borradores` | Prefijos de servicio-eventos en ADR-003. |
| `codigo/mensaje/detalles/trazaId` | Problem Details y `errores[]` | Formato común de E2 y del Gateway. |

La captura de Swagger y la colección Postman de `docs/api/` acreditan el taller
0.2.0; no validan esta adaptación. No se reutilizan como evidencia de E2.

## Validación estática

Desde la raíz del repositorio, con Node.js y npm:

```powershell
npx --yes @redocly/cli@2.87.0 lint api/openapi.yaml
```

Las advertencias por ausencia de licencia y servidor local se conservan: el
equipo debe decidir su licencia y la PoC usa localhost. La validación estática
no demuestra autenticación, persistencia ni ejecución a través del Gateway.

En esta integración Redocly 2.87.0 terminó sin errores y con esas dos
advertencias. En la revisión de la adaptación inicial de seis operaciones se comprobaron con
JSON Schema 56 usos de ejemplos de solicitud y respuesta, las referencias locales
y su seguridad. Ese resultado corresponde a dicha revisión, anterior al contrato
integrado de diez operaciones de la versión 2.3.0. Se verificó que los esquemas rechazan un propietario impuesto en
el cuerpo del borrador, un nombre vacío, una lista de errores vacía y un tamaño
de página superior a 50. Los siete archivos archivados en `docs/api/` conservan
su contenido respecto del commit de transferencia `9bd6ddc`.

Los bloques de autoría en `api/openapi.yaml` separan las operaciones de
`servicio-eventos` (Jordan), `servicio-consulta` y `servicio-usuarios`
(Washington Apunte) sin duplicar `paths` ni `components`. Las operaciones
implementadas en los tres microservicios y enrutadas por el API Gateway
cuentan con contratos alineados en la versión `2.3.0`.

## Asistencia de IA

Se utilizó Codex, modelo GPT-6.1 Sol, para la comparación de contratos, las
correcciones de su adaptación a E2 y la asistencia técnica en la validación
estática. Este apoyo está incluido en la declaración acumulativa del informe,
en `docs/secciones/e2-14-ia-jordan.tex`.

Jordan ejecutó personalmente la validación de OpenAPI y la consulta autenticada
al Gateway desde VS Code. Las capturas originales están en
[`jordan-01-openapi-validado.png`](../evidencias/ejecucion/jordan-01-openapi-validado.png)
y [`jordan-02-gateway-con-token.png`](../evidencias/ejecucion/jordan-02-gateway-con-token.png).
Las demás comprobaciones asistidas conservan sus registros y su alcance propio.

## Sesión de diseño del equipo

El 6 de diciembre de 2026, Washington Apunte, Jordan Loor y Steffanny Loor
participaron en la sesión de diseño. Dibujaron el bosquejo de usuarios, eventos
y consulta, y revisaron las rutas del Gateway, el puerto público 8000, las
bases propias y el tratamiento de fallos. El bosquejo y las dos capturas de
la misma reunión se conservan en [`evidencias/diseno/`](../evidencias/diseno/).
La sesión consta en [`BITACORA.md`](../BITACORA.md) y en el informe de E2.

## Contrato propuesto de mensajería

El acuerdo de E2 mantiene RabbitMQ y el exchange topic `srei.eventos`, con
`evento.aprobado`, `evento.actualizado` y `evento.cancelado`. El acuerdo inicial comprendía broker operativo y exchange declarado. El 6 de
diciembre el equipo decidió posponer también ese despliegue y conservar los
siete contenedores existentes. Compose no contiene el broker y este contrato
no acredita su ejecución ni modifica el contrato REST implementado.

`api/eventos.schema.json` propone el sobre y los cuerpos de esos tres mensajes.
No forma parte del contrato HTTP ni demuestra publicación o consumo. La decisión
y las reglas propuestas de recuperación están en
`docs/adr/ADR-004-comunicacion-sincrona-asincrona.md`. Los campos y las políticas
detalladas constituyen una propuesta técnica de diseño; los nombres de los
eventos y la elección del broker están confirmados. El esquema documenta el
diseño de una futura integración del broker.

Validación documental desde la raíz, con Python 3.12 y jsonschema 4.26.0:

```powershell
python -m pip install jsonschema==4.26.0
python api/validar-eventos.py
```

La comprobación acepta tres ejemplos y rechaza siete casos inválidos. El
verificador de fechas con zona horaria se declara explícitamente para no depender
de una extensión opcional del validador. No se conecta con RabbitMQ.
