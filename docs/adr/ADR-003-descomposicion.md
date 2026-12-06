# ADR-003: Descomposición de SREI en tres microservicios detrás de un API Gateway

| Campo | Valor |
|---|---|
| Estado | Aceptado |
| Fecha | 3 de diciembre de 2026 |
| Autor | Washington Apunte (Arquitecto) |
| Entrega | E2 del PFC |
| Relacionados | ADR-001 (la IA solo se llama desde servicio-eventos), ADR-002 (REST/HTTP síncrono, INT-01), ADR-004 (comunicación asíncrona) |
| Diagrama | Diagrama de contenedores v1.3 |

## Resumen

- **Decisión:** dividir SREI en servicio-usuarios (8082), servicio-eventos (8080) y servicio-consulta (8081), cada uno con su propia base PostgreSQL 18, detrás de un API Gateway (8000) que es la única entrada y valida el JWT.
- **Opciones descartadas:** monolito modular, y dos servicios con la autenticación dentro de uno de ellos.
- **Lo que se gana:** si una parte se pone lenta o se cae (por ejemplo, la IA de servicio-eventos), el inicio de sesión sigue funcionando y servicio-consulta devuelve un 503 claro solo en lo que depende de eventos en las pruebas con servicio pausado; el token se valida en un solo lugar; cada servicio es dueño de sus datos.
- **Lo que se paga:** siete contenedores (ocho si el ADR-004 incorpora RabbitMQ), ningún JOIN entre bases, un salto de red más por petición y el Gateway como punto único de fallo.

## 1. Contexto

### 1.1 Cómo quedó SREI al cerrar la E1

SREI terminó la E1 con dos servicios Spring Boot: servicio-eventos (8080) y servicio-consulta (8081). Había dos decisiones tomadas:

- **ADR-001:** la llamada al servicio externo de IA generativa (el que genera imágenes) sale solo de servicio-eventos.
- **ADR-002:** los servicios se comunican por REST/HTTP síncrono. El enlace implementado es INT-01 (consulta → eventos): consulta espera 0,5 s para conectar y 1 s para leer, 1,5 s como máximo, y si eventos no responde devuelve 503 con un mensaje claro.

Las mediciones de la E1 cumplieron los dos requisitos de rendimiento:

| Requisito | Qué exige | Medido en la E1 |
|---|---|---|
| RNF-01 | Máximo 1,0 s por petición (deseable 0,1 s) | Promedio 0,0046 s; máximo 0,0148 s |
| RNF-02 | 503 con mensaje claro en máximo 2 s, sin que se caiga servicio-consulta | 5 de 5 en 503, entre 0,018 y 0,039 s |

Aun así quedaron tres problemas abiertos:

1. **R-04 solo estaba cubierto dentro de consulta.** El riesgo es que, si servicio-eventos se cae o se cuelga, consulta dé un 500 o se quede esperando. Los tiempos de INT-01 evitan esa espera, pero el cliente llamaba directo a 8080 y 8081: si el que se colgaba era el servicio al que llamaba, nada cortaba la espera, y nada dejaba de mandar peticiones a un servicio que ya estaba caído. Además, la prueba de RNF-02 fueron 5 peticiones: demostró el comportamiento, no lo que pasa con más tráfico.
2. **No había autenticación.** No existían cuentas, roles ni token; cualquiera que conociera la dirección podía llamar a cualquier operación.
3. **No había un punto de entrada.** El cliente tenía que conocer dos puertos y no existía un lugar común para aplicar seguridad, límites ni un formato de error único.

### 1.2 Qué cambia en la E2

El enunciado de la E2 pide un API Gateway como único punto de entrada, autenticación con JWT validada en el Gateway y al menos dos microservicios, cada uno con su base de datos. También pide el contrato OpenAPI 3 y una PoC en contenedores Docker que arranque con `docker compose up`.

El enunciado no exige servicio-usuarios. Ese servicio es una decisión del equipo que ya venía del diagrama de la E1 y del RNF-04, y este ADR la justifica frente a la opción de meter la autenticación en uno de los servicios existentes (alternativa B).

Eso obliga a decidir cómo se parte el sistema. Como servicio-eventos y servicio-consulta ya cubren el mínimo de dos microservicios, la pregunta de fondo es dónde viven las cuentas, los roles y la emisión del token. Además, con una sola entrada hay que fijar qué prefijo de ruta pertenece a qué servicio, y con una base por servicio hay que definir de quién es cada dato y cómo lo obtienen los demás.

### 1.3 Lo que pesa en la decisión

- **No se distribuye por velocidad.** Blinowski et al. (2022) encontraron que, en una sola máquina, el monolito rindió más, y la PoC corre en una sola máquina. En la E1 ya se aceptaron los costos: más piezas que levantar, cada una con su puerto y su base, y ningún JOIN entre servicios. SREI se distribuye porque el PFC lo exige y para aislar fallos.
- **RNF-01 (1,0 s).** El argumento de la E1 sigue en pie: si la IA, que es la parte lenta, ocupa hilos del mismo servidor que atiende el inicio de sesión y las inscripciones, su lentitud se contagia a todo SREI y ese 1,0 s deja de estar garantizado.
- **RNF-02 (503 en 2 s).** Para responder un 503 claro a tiempo hace falta un punto donde cortar la espera. Entre servicios ese punto existe (los tiempos de INT-01 y, ahora, los del Gateway); dentro de un mismo proceso, la llamada lenta retiene el hilo que atiende la petición.
- **Cómo se leen juntos.** RNF-01 rige la operación normal y RNF-02 el caso de falla. Por eso, desde la E1, INT-01 puede esperar hasta 1,5 s: ese tiempo solo se consume cuando servicio-eventos no responde, y en ese caso lo exigido es el 503 en menos de 2 s.

## 2. Alternativas consideradas

### Alternativa A: monolito modular

- **Qué es:** una sola aplicación Spring Boot con una sola base, separada por dentro en módulos (eventos, consulta, usuarios).
- **Ventaja:** es lo más simple de levantar (la aplicación y su base), conserva los JOIN y las transacciones locales y no tiene saltos de red. Según Blinowski et al. (2022), en una sola máquina incluso rendiría más.
- **Costo:** todo comparte el mismo proceso y los mismos hilos. Una llamada lenta a la IA ocupa hilos que también necesitan el inicio de sesión y las inscripciones, que es el contagio descrito en la E1. Se podría dar a la IA un grupo de hilos aparte, pero un error de memoria o un reinicio de esa parte seguiría dejando caído todo SREI.
- **Por qué no:** no cumple el requisito del PFC ni el enunciado de la E2, y no aísla el fallo que motivó distribuir.

### Alternativa B: dos servicios, con la autenticación dentro de uno

- **Qué es:** mantener servicio-eventos y servicio-consulta, con el Gateway delante, y meter las cuentas, los roles y la emisión del token en uno de los dos.
- **Ventaja:** cumple el mínimo del enunciado (Gateway, JWT y dos microservicios con su base) con un servicio y una base menos, o sea, dos contenedores menos que la alternativa C, y con menos configuración.
- **Costo:** mezcla responsabilidades que fallan por motivos distintos.
  - En servicio-eventos, el inicio de sesión compartiría hilos con la llamada a la IA (ADR-001), justo el contagio que se quiere evitar, y la clave que firma los tokens quedaría en el servicio que habla con un sistema externo.
  - En servicio-consulta, el inicio de sesión quedaría en un servicio cuyos hilos esperan hasta 1,5 s en INT-01 cuando eventos falla, y las credenciales compartirían base con inscripciones, asistencias y comentarios.
- **Por qué no:** aunque cumple el enunciado, no aísla el inicio de sesión. Si cae el servicio que aloja la autenticación, nadie puede iniciar sesión aunque el otro servicio esté bien, y mientras funciona, el inicio de sesión queda expuesto a la lentitud de la IA o a las esperas de INT-01, según dónde se ponga. Además, servicio-usuarios ya estaba previsto desde la E1 (diagrama de la E1 y RNF-04).

### Alternativa C: tres servicios más API Gateway (elegida)

- **Qué es:** servicio-usuarios (8082), servicio-eventos (8080) y servicio-consulta (8081), cada uno con su base PostgreSQL 18, detrás de un Gateway (8000) que es el único puerto publicado.
- **Ventaja:** cada falla queda en su servicio: si eventos o la IA se ponen lentos, el inicio de sesión sigue respondiendo. El token se valida en un solo lugar y cada servicio es dueño de sus datos.
- **Costo:** siete contenedores (ocho si el ADR-004 incorpora RabbitMQ), ningún JOIN entre bases, un salto de red más por petición, más configuración y un Gateway que, si se cae, deja todo inaccesible.
- **Por qué sí:** B también cumple el enunciado, pero C es la única de las tres que separa el inicio de sesión de los fallos de eventos y de consulta, justo donde la E1 ubicó el problema, y además mantiene servicio-usuarios, previsto desde la E1 (diagrama de la E1 y RNF-04). Sus costos y cómo se mitigan están en la sección 4.

### Comparación

| Criterio | A. Monolito modular | B. Dos servicios + autenticación adentro | C. Tres servicios + Gateway |
|---|---|---|---|
| Una IA lenta frena el inicio de sesión | Sí | Sí, si la autenticación va en eventos | No |
| Un servicio caído impide iniciar sesión | Sí (es un solo proceso) | Sí, si cae el que aloja la autenticación | Solo si cae servicio-usuarios o el Gateway |
| Cumple el PFC y el enunciado de la E2 | No | Sí (Gateway, JWT y dos servicios con su base) | Sí |
| Contenedores en la PoC | 2 | 5 | 7 (8 si el ADR-004 incorpora RabbitMQ) |
| JOIN entre datos de distintas áreas | Sí | Solo dentro de cada servicio | Solo dentro de cada servicio |
| Rendimiento en una sola máquina | El mejor (Blinowski et al., 2022) | Menor (salto extra) | Menor (salto extra) |

## 3. Decisión

Se adopta la alternativa C: SREI queda dividido en tres microservicios Spring Boot, cada uno con su propia base PostgreSQL 18, y un API Gateway como único punto de entrada. El diagrama de contenedores v1.3 ya muestra esta estructura (gateway 8000, usuarios 8082, consulta 8081, eventos 8080 y los enlaces INT-01 a INT-06).

### 3.1 Qué hace y qué no hace cada pieza

**gateway** · puerto 8000, el único publicado al host · sin base

- Hace: recibe todas las peticiones y las manda al servicio dueño del prefijo; valida firma y vigencia del JWT; borra cualquier `X-Usuario-Id` o `X-Usuario-Rol` que venga del cliente y pone los suyos, tomados del token; aplica tiempos de espera, reintentos, circuit breaker y límite de solicitudes; responde sus propios errores en Problem Details.
- No hace: no emite tokens, no guarda datos y no tiene reglas de negocio.

**servicio-usuarios** · puerto 8082 · base db-usuarios

- Hace: cuentas, roles, inicio de sesión, refresco del token y registro de usuarios externos. Es el único que emite el JWT.
- No hace: no maneja eventos, inscripciones ni asistencias, y no revisa el token de cada petición (eso lo hace el Gateway).

**servicio-eventos** · puerto 8080 · base db-eventos

- Hace: borradores, propuestas y eventos. Es el único que llama a la IA (ADR-001) y es quien atiende INT-01.
- No hace: no emite ni valida tokens (trabaja con los encabezados del Gateway) y no lee bases ajenas.

**servicio-consulta** · puerto 8081 · base db-consulta

- Hace: en la PoC expone `GET /api/consultas/evento/{id}` pidiendo el detalle a servicio-eventos por INT-01 y cuenta con la base db-consulta (tabla `inscripciones` migrada con Flyway). Quedan previstos para fases siguientes los endpoints REST de inscripciones, asistencias, comentarios, encuestas, estadísticas e informes.
- No hace: no llama a la IA, no lee db-eventos y no publica nada bajo `/api/v1/eventos`.

### 3.2 Una base por servicio

Cada servicio es el único que lee y escribe su base: db-usuarios, db-eventos y db-consulta. Ninguna publica puertos al host, así que solo se alcanzan desde la red interna de Docker, y cada servicio recibe por variables de entorno las credenciales de su base y de ninguna otra.

Se decide así porque un cambio en las tablas de un servicio no rompe a los otros; porque si una base falla solo cae su dueño (con db-consulta caída, el inicio de sesión sigue funcionando); y porque, si dos servicios compartieran tablas, seguirían acoplados aunque corran en contenedores distintos.

**Si un servicio necesita datos de otro, los pide por la API, nunca por la base.** El caso que ya existe es INT-01. Las reglas son:

- Entre bases solo viajan identificadores: db-consulta guarda el id del evento y el id del usuario (el que llega en `X-Usuario-Id`), no copias de sus datos.
- Toda llamada nueva entre servicios lleva sus tiempos de espera y su 503, igual que INT-01, y no puede pasar de 1,5 s en total por petición, aunque encadene dos llamadas. Si alguna necesitara más, se revisa este ADR, porque el tiempo del Gateway (sección 3.5) depende de ese tope.
- Si algún día hace falta una copia (por ejemplo, para un informe), se acepta que pueda estar atrasada un tiempo. Cómo se propagan los cambios entre servicios se decide en el ADR-004.

### 3.3 Un solo punto de entrada

El Gateway (8000) es el único puerto publicado; 8080, 8081 y 8082 solo existen dentro de la red de Docker. Se decide así porque:

- el cliente conoce una sola dirección;
- el JWT se valida en un solo lugar, en vez de repetir el mismo código de seguridad en tres servicios;
- como los servicios no se alcanzan desde afuera, pueden confiar en `X-Usuario-Id` y `X-Usuario-Rol`. Esa confianza solo vale porque el Gateway borra esos encabezados si llegan del cliente y después pone los suyos (`sub` → `X-Usuario-Id`, `rol` → `X-Usuario-Rol`);
- tiempos de espera, circuit breaker, límite de solicitudes y formato de error se aplican igual para todos, en un solo sitio.

### 3.4 Rutas del Gateway

Cada prefijo pertenece a un solo servicio. Todo lo que no esté en la lista de operaciones sin token exige `Authorization: Bearer`; si el token falta, tiene mala firma o venció, el Gateway responde 401 sin llegar al servicio.

| Prefijo | Servicio | Puerto interno | Token |
|---|---|---|---|
| `/api/v1/auth/**` | servicio-usuarios | 8082 | No en inicio de sesión, refresco del token y registro de usuarios externos; sí en lo demás |
| `/api/v1/usuarios/**` | servicio-usuarios | 8082 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/roles/**` | servicio-usuarios | 8082 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/borradores/**` | servicio-eventos | 8080 | Sí (prefijo enrutado; operaciones solo en contrato OpenAPI) |
| `/api/v1/propuestas/**` | servicio-eventos | 8080 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/eventos/**` | servicio-eventos | 8080 | Sí |
| `/api/consultas/**` | servicio-consulta | 8081 | Sí (operativo `GET /api/consultas/evento/{id}`) |
| `/api/v1/inscripciones/**` | servicio-consulta | 8081 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/asistencias/**` | servicio-consulta | 8081 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/comentarios/**` | servicio-consulta | 8081 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/encuestas/**` | servicio-consulta | 8081 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/estadisticas/**` | servicio-consulta | 8081 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/api/v1/informes/**` | servicio-consulta | 8081 | Sí (prefijo enrutado; sin endpoints implementados en la PoC) |
| `/actuator/health` | el propio Gateway | 8000 | No |

- **Operaciones sin token (lista cerrada):** inicio de sesión, refresco del token, registro de usuarios externos y `/actuator/health`. En las tres primeras la persona todavía no tiene un token válido (o el suyo ya venció), y el healthcheck de Docker tiene que consultar el estado sin credenciales. Cada servicio también expone su `/actuator/health`, pero solo dentro de la red de Docker.
- **Del Actuator solo se publica `health`.** El endpoint de administración del Gateway (`/actuator/gateway`) no se expone, porque permite ver y cambiar rutas.
- **Eventos próximos.** La lista que arma servicio-consulta con datos de INT-01 va bajo uno de los prefijos de consulta, nunca bajo `/api/v1/eventos`: ese prefijo es de servicio-eventos y el Gateway mandaría la petición al servicio equivocado.

### 3.5 Tiempos de espera y resiliencia

El Gateway implementa `connect-timeout` de `500 ms`, `response-timeout` de `1800 ms`, `TimeLimiter` de `2 s`, un reintento en `GET` ante `ConnectException`, circuit breaker por ruta en Resilience4j (`slidingWindowSize: 10`, `minimumNumberOfCalls: 5`, `failureRateThreshold: 50 %`, `waitDurationInOpenState: 10 s`) y fallback `/fallback/{servicio}` que devuelve `503` o `504` en Problem Details (`application/problem+json`). El comportamiento con servicio detenido, pausado y con el circuito abierto ya fue medido en la PoC (sección 4.3); el límite de solicitudes (`429`) no está implementado en esta PoC.

| Tramo | Conexión | Lectura | Máximo | Al superarse | Estado |
|---|---|---|---|---|---|
| INT-01: consulta → eventos | 0,5 s | 1 s | 1,5 s | servicio-consulta responde 503 (`No fue posible consultar el servicio de eventos.`) | Implementado en `GET /api/consultas/evento/{id}`; medido con servicio detenido en E2 (`washington-25`) |
| Gateway → cualquier servicio | 500 ms (`connect-timeout`) | 1800 ms (`response-timeout`) | `TimeLimiter` 2 s | Fallback `/fallback/{servicio}` devuelve `504` (timeout) o `503` (conexión) en Problem Details | Implementado en Gateway y medido con servicio detenido (`504` de `1,8079` a `1,8229 s` en `servicio-eventos` `/api/v1/eventos` y de `1,815` a `1,838 s` en `servicio-consulta` `/api/consultas/evento/101`) y con servicio pausado (con `servicio-consulta` pausado: `504` de `1,812` a `1,814 s` en 3 llamadas y luego `503` inmediato por circuito abierto; con `servicio-eventos` pausado: el Gateway ya no corta y `servicio-consulta` responde su propio `503` en `1,02` a `1,16 s`) |
| Circuit breaker de la ruta abierto | — | — | inmediato | Gateway devuelve `503` en Problem Details sin esperar al servicio | Implementado (`10` llamadas, mín. `5`, `50 %`, abierto `10 s`) y medido (`6,1` a `24,5 ms` en `washington-19`) |

```
0 s ─────────────── 1,5 s ─────────── 1,8 s ──────── 2,0 s
                    INT-01 corta      response-       TimeLimiter /
                    (503 de           timeout         límite de RNF-02
                    consulta)         del Gateway
```

**Por qué 1800 ms (`1,8 s`) y `TimeLimiter` de `2 s`.** El tiempo de respuesta del Gateway debe caer entre `1,5 s` y `2 s`:

- **Más de 1,5 s:** si el Gateway cortara antes que INT-01, el cliente recibiría el 504 del Gateway en vez del 503 con mensaje claro que arma servicio-consulta, que es el que pide RNF-02.
- **Menos de 2 s:** la respuesta, sea cual sea, tiene que llegar al cliente dentro de los 2 s de RNF-02.
- **`1800 ms` (`1,8 s`)** deja `0,3 s` por encima de INT-01 para que consulta arme su `503` y lo devuelva, y `0,2 s` por debajo del límite para que el Gateway arme y envíe su propio error. A su vez, `ConfiguracionResiliencia.java` fija explícitamente `TimeLimiter` en `2 s` para que no corte a `1 s` por defecto antes que INT-01 ni antes que `response-timeout`.

**Ajuste y comportamiento observado.** Con `servicio-eventos` detenido mediante `docker stop`, el Gateway devolvió en `/api/v1/eventos` respuestas `504` de `1,8079` a `1,8229 s` junto con un `503` a `~0,47 s`, y luego `503` inmediatas (`6,1` a `24,5 ms`) con el circuito abierto; en `servicio-consulta` (`/api/consultas/evento/101`) dio `504` a `1,815` y `1,838 s`, y `503` a `1,346`, `0,032` y `0,034 s`. Con servicio pausado (`docker compose pause`), al pausar `servicio-eventos`, `servicio-consulta` respondió `503` en `1,02` a `1,16 s`; y al pausar `servicio-consulta`, el Gateway devolvió `504` a `1,81 s` y luego `503` inmediato por el circuito abierto.

**Reintentos.** Solo en GET, como máximo uno (`retries: 1`) y solo cuando ocurre `java.net.ConnectException` (por ejemplo, un contenedor que se está reiniciando). No se reintentan POST, PUT, PATCH ni DELETE: un POST repetido podría duplicar una operación no idempotente. Tampoco se reintenta un 503 que ya devolvió servicio-consulta, porque significa que consulta ya esperó a eventos y decidió que no está disponible. Por defecto, el filtro `Retry` de Spring Cloud Gateway también reintenta respuestas `5xx`; en la primera medición de la prueba 3 eso convertía el `503` de `servicio-consulta` (`~1 s`) en un `504` a `~2,0 s` al cortar el `TimeLimiter`, y se corrigió desactivando la serie `5xx` con `series` vacío (`series: []`) en las tres rutas.

**Circuit breaker por ruta.** Cada ruta del Gateway tiene su propia instancia (`servicio-usuarios`, `servicio-eventos`, `servicio-consulta`) configurada con ventana de `10` llamadas, mínimo de `5` llamadas, umbral del `50 %` y `10 s` en estado abierto. Cuando el circuito se abre, el Gateway responde `503` inmediato en `application/problem+json` sin afectar las rutas de los otros servicios. Con `servicio-eventos` detenido se confirmó este rechazo rápido, y con `servicio-consulta` pausado el circuito se abrió tras varios `504` y las llamadas siguientes devolvieron `503` inmediato (`0,007` y `0,023 s`).

**Límite de solicitudes.** Va en el Gateway y, cuando se supera, responde `429`. El `RequestRateLimiter` de Spring Cloud Gateway trae implementación para Redis, y agregar Redis sería un contenedor más solo para esto; por eso, cuando se implemente, será con contadores en memoria mediante un limitador propio (por ejemplo, Bucket4j). En esta PoC no está implementado y queda documentado para iteraciones posteriores.

**Consecuencia para la IA.** Si una operación de servicio-eventos tuviera que esperar a la IA dentro de la misma petición y la IA tardara más de `1,8 s`, el Gateway respondería `504`. Por eso esa llamada no puede quedar síncrona dentro de una petición; la comunicación asíncrona se trata en el ADR-004.

### 3.6 Seguridad y formato de error

- Solo servicio-usuarios emite el JWT, firmado con HS256. Lleva `sub`, `rol` y `exp`, y el token de acceso dura 15 minutos.
- El Gateway valida firma y vigencia y reenvía `X-Usuario-Id` y `X-Usuario-Rol`; cada servicio usa el rol para decidir qué permite.
- La clave de firma llega por variable de entorno solo a servicio-usuarios y al Gateway. No se escribe en el repositorio, ni en el `docker-compose.yml`, ni en este documento.

Todos los errores salen en Problem Details (RFC 9457, tipo `application/problem+json`, con `type`, `title`, `status` y `detail`), también los que genera el propio Gateway:

| Código | Lo genera | Cuándo |
|---|---|---|
| 401 | Gateway | Falta el token, la firma no coincide o el token venció |
| 403 | El servicio, según `X-Usuario-Rol` (o el Gateway, si una ruta entera queda reservada a un rol) | El token es válido, pero el rol no permite la operación (previsto; sin operaciones con restricción por rol implementadas) |
| 429 | Gateway | Se superó el límite de solicitudes (no implementado en la PoC) |
| 503 | Gateway | El circuit breaker de la ruta está abierto o falla la conexión |
| 503 | servicio-consulta | INT-01 no obtuvo respuesta de servicio-eventos (`GET /api/consultas/evento/{id}`) |
| 504 | Gateway | El servicio no responde dentro de `1800 ms` (`response-timeout`) o `2 s` (`TimeLimiter`) |

## 4. Consecuencias

### 4.1 Positivas

- **Aislamiento de fallos.** Si servicio-eventos o la IA se ponen lentos o se caen, el inicio de sesión sigue respondiendo y consulta devuelve un 503 claro solo en lo que depende de eventos en las pruebas con servicio pausado (RNF-02). Es lo que la E1 pedía al argumentar contra el monolito; en la sección 4.3 se comprobó con `servicio-eventos` detenido (prueba 2) y con `servicio-eventos` pausado: `servicio-consulta` devolvió `503` en `1,02` a `1,16 s` (prueba 3) y el login respondió `200` en `0,105 s` (prueba 6).
- **El token se valida en un solo lugar.** La validación vive solo en el Gateway; los servicios no tocan el token, solo leen dos encabezados.
- **Cada servicio con su base.** Cambiar las tablas de consulta no obliga a tocar eventos ni usuarios, y una base caída solo afecta a su dueño.
- **Menos superficie expuesta.** Hacia afuera solo existe el puerto 8000; ni las bases ni los puertos 8080 a 8082 se alcanzan desde el host.
- **Errores predecibles.** El cliente recibe siempre el mismo formato, venga el error del Gateway o de un servicio.

### 4.2 Negativas y cómo se mitigan

| Costo | Cómo se nota en SREI | Mitigación |
|---|---|---|
| Consistencia eventual entre bases | Si se cancela un evento en servicio-eventos, las inscripciones de servicio-consulta siguen apuntando a él hasta que consulta vuelva a preguntar. No hay JOIN para cruzar datos. | Entre bases solo viajan identificadores, consulta pide el estado del evento por INT-01 cuando lo necesita y la propagación de cambios se decide en el ADR-004. |
| Más contenedores | Siete contenedores (ocho si el ADR-004 incorpora RabbitMQ) en una sola máquina: más memoria y un arranque con orden, porque cada servicio necesita su base lista. | `docker compose up` levanta todo; healthchecks (`/actuator/health` en servicios y Gateway, `pg_isready` en las bases) y `depends_on` con `condition: service_healthy`. |
| Gateway como punto único de fallo | Si el Gateway cae, nada es accesible aunque los servicios estén bien. | El Gateway no tiene base ni reglas de negocio, así que reinicia rápido; en el compose lleva `restart: unless-stopped` y healthcheck. Varias instancias quedan fuera de la E2. |
| Más configuración | 13 prefijos, tiempos, circuit breakers, clave del JWT y errores que deben coincidir en el diagrama v1.3, el contrato OpenAPI, el `docker-compose.yml`, la configuración del Gateway y este ADR. | Este ADR es la referencia: puertos, rutas y tiempos se copian de aquí y se revisan antes de cada commit. |
| Un salto de red más | Toda petición pasa por el Gateway y las que usan INT-01 hacen dos saltos, frente al 1,0 s de RNF-01. | El máximo de la E1 fue 0,0148 s, y por el Gateway en E2 dio promedio `0,0201 s` y máximo `0,0399 s` (prueba 1 de la sección 4.3). |
| Clave compartida (HS256) | La misma clave firma y verifica: quien la tenga podría emitir tokens. | Solo servicio-usuarios y el Gateway la reciben, por variable de entorno. Pasar a RS256, con el que el Gateway solo necesitaría la clave pública, queda como mejora. |
| Token que no se puede revocar antes de vencer | Si a alguien le quitan un rol, su token anterior sigue valiendo hasta que vence. | El acceso dura 15 minutos y el refresco pasa por servicio-usuarios, que puede negarlo. |
| Hilos de consulta esperando en INT-01 | Con eventos colgado, cada petición que use INT-01 retiene un hilo de consulta hasta 1,5 s. El circuit breaker del Gateway protege rutas, no esa llamada interna. | Si las pruebas con más tráfico muestran que consulta se satura, se agrega un circuit breaker en el cliente de INT-01, dentro de consulta. |
| Límite en memoria | Los contadores se pierden al reiniciar el Gateway y no se comparten entre instancias. | Sirve con una sola instancia; si un día hay varias, se pasa a un almacén compartido (para eso el RequestRateLimiter trae Redis). |

### 4.3 Comprobaciones en la PoC

Las pruebas 1, 5 y 7 se hicieron antes de agregar `series: []` en `Retry` y no se repitieron porque el cambio solo toca el reintento de respuestas `5xx`. La prueba 6 también se midió con esa configuración anterior, mientras que las pruebas 2, 3 y 4 se hicieron el `06/12/2026` con la configuración final. Todas entraron por el puerto `8000` (`http://localhost:8000`).

| # | Prueba | Cómo se provoca | Resultado esperado | Resultado obtenido |
|---|---|---|---|---|
| 1 | RNF-01 a través del Gateway | Repetir las consultas medidas en la E1 por el puerto `8000` (`/api/consultas/evento/101`) | Promedio y máximo por debajo de 1,0 s (en la E1, sin Gateway: 0,0046 s y 0,0148 s) | `30/30` en `200`, promedio `0,0201 s`, máximo `0,0399 s` en `/api/consultas/evento/101` (cumple `< 1,0 s`; `washington-24`) |
| 2 | R-04, servicio caído | `docker stop srei-servicio-eventos-1` y pedir `/api/consultas/evento/101` (`INT-01`) | 503 en Problem Details en menos de 2 s | `5/5` bajo `2,0 s`: `2 x 504` (`1,84` y `1,81 s`) y `3 x 503` (`1,35`; `0,032` y `0,034 s`); cumple el tiempo límite, pero no el código `503` en todas las llamadas. (Corrida anterior en `washington-25`: `504` a `1,89` y `1,81 s`; `503` a `1,23`, `0,018` y `0,018 s`) |
| 3 | R-04, servicio colgado | `docker compose pause servicio-eventos` y repetir la petición | 503 de consulta (no un 504 del Gateway) antes de 1,8 s, porque INT-01 corta a 1,5 s | `5 x 503` de `servicio-consulta` (`application/problem+json`), de `1,016` a `1,158 s`; cumple. Antes del cambio dio `504` a `~2,0 s` (`2,009` a `2,131 s`) por el reintento de los `5xx` |
| 4 | Tiempo del Gateway | `docker compose pause servicio-consulta` | 504 cerca de los 1,8 s (sin que el `TimeLimiter` de `2 s` corte antes) | `3 x 504` de `1,812` a `1,814 s` y `2 x 503` inmediatos (`0,007` y `0,023 s`) por circuito abierto; cumple |
| 5 | Circuit breaker | Repetir llamadas a un servicio detenido (`servicio-eventos`) | 503 inmediato del Gateway, sin esperar los 1,8 s | `503` inmediato entre `6,1` y `24,5 ms` en `/api/v1/eventos` con `servicio-eventos` detenido (cumple; `washington-19`) |
| 6 | Aislamiento | Iniciar sesión durante las pruebas 2 a 5 | El inicio de sesión responde normal | Login `200`, `Bearer`, `0,105 s` con `servicio-eventos` pausado; cumple (medida con la configuración anterior) |
| 7 | Token | Llamar a una ruta protegida sin token, con token inválido o con uno vencido | 401 en Problem Details | Sin token, con token inválido (`abc.def.ghi`) y usando el token de refresco como portador responde `401` en `application/problem+json` con `WWW-Authenticate: Bearer`; token vencido no probado en contenedores (`washington-10`, `washington-15`) |

### 4.4 Fuera de alcance en la E2

- El cliente móvil y el servicio externo de IA aparecen en el diagrama v1.3, pero no se implementan en la E2. La regla del ADR-001 se mantiene: cuando la IA exista, solo servicio-eventos la llamará.
- La comunicación asíncrona entre servicios, incluida la propagación de cambios entre bases, se decide en el ADR-004.
- Varias instancias del Gateway, RS256 y la revocación inmediata de tokens.

## Referencias

- Blinowski, G., Ojdowska, A., & Przybyłek, A. (2022). Monolithic vs. microservice architecture: A performance and scalability evaluation. *IEEE Access, 10*, 20357–20374. https://doi.org/10.1109/ACCESS.2022.3152803
- Nottingham, M., Wilde, E., & Dalal, S. (2023). *Problem details for HTTP APIs* (RFC 9457). IETF. https://www.rfc-editor.org/rfc/rfc9457
- Documento de la E1 de SREI: RNF-01, RNF-02, R-04, ADR-001 y ADR-002.
- Diagrama de contenedores v1.3.