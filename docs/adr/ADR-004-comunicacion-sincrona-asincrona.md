# ADR-004: Comunicación síncrona y asíncrona del SREI

- Estado: RabbitMQ confirmado como decisión de diseño; despliegue no incorporado a la PoC de E2 por decisión operativa del equipo del 6 de diciembre. Mensajes y recuperación permanecen como propuesta técnica.
- Actividad: TA-PFC-E2, grupo ALL.
- Fecha de incorporación documental: 5 de diciembre de 2026.
- Responsable del apartado: Jordan Loor, Requisitos y Documentación.
- Confirmación de alcance: `docs/fuentes/acuerdo-mensajeria-E2.txt`.
- Esquemas: `api/eventos.schema.json`.

## Contexto

ADR-002 usa REST/HTTP síncrono para INT-01: consulta necesita una respuesta de eventos para completar esa petición. ADR-003 conserva tres dueños de datos y un Gateway. Mantener todas las lecturas entre servicios como dependencias síncronas acopla la disponibilidad de consulta a eventos. A la vez, una copia local no debe usarse para confirmar una inscripción sin resolver la vigencia del evento y los cupos.

La confirmación del 5 de diciembre, transmitida por Jordan, mantiene RabbitMQ y tres eventos; la encargada informó que lo había incluido en su Compose inicial. El 6 de diciembre el equipo decidió cerrar la PoC con los siete contenedores existentes y no agregar el broker, para evitar cambiar capturas y videos sin tiempo de verificar una nueva integración. El Compose sigue sin contener RabbitMQ. Se registra esa decisión operativa sin presentar el broker como ejecutado ni convertir la elección tecnológica en una prueba de mensajería.

## Opciones

1. REST para consultas y propagación mediante consultas periódicas. Reutiliza el mecanismo de E1, pero retrasa las actualizaciones según el intervalo y añade llamadas aun cuando no cambia un evento.
2. RabbitMQ para cambios de eventos, con REST para solicitudes que exigen respuesta inmediata. Es la elección confirmada del equipo y permite separar las actualizaciones de las lecturas críticas.
3. Sustituir el broker por Kafka. Requeriría cambiar el acuerdo y la configuración; no hay una decisión del equipo que justifique ese reemplazo para esta entrega.

## Decisión tecnológica confirmada

Se conserva RabbitMQ, exchange `srei.eventos` de tipo `topic`, y las claves `evento.aprobado`, `evento.actualizado` y `evento.cancelado`. Servicio-eventos es el productor del cambio de su agregado. Servicio-consulta es el consumidor previsto para actualizar su información de lectura. Un exchange topic enruta según la clave y los bindings; no reemplaza las colas de almacenamiento. Fuente: https://www.rabbitmq.com/docs/exchanges

El alcance inicial acordado comprendía broker operativo y exchange declarado, sin publicar y consumir todo el flujo. La decisión posterior del 6 de diciembre pospone también ese despliegue. La PoC ejecutable de E2 conserva las consultas HTTP y no acredita ninguno de esos componentes de mensajería.

## Propuesta de contrato de eventos

El sobre contiene `eventId` (UUID de mensaje), `tipo`, `versionEsquema=1`, `ocurridoEn` con zona horaria, `productor=servicio-eventos`, `eventoId` numérico, `versionEvento` positiva y `datos`. La clave de enrutamiento coincide con `tipo`. Cada cambio del agregado incrementa `versionEvento`; un reintento conserva `eventId`. La versión del esquema y la del agregado resuelven problemas diferentes.

Los eventos aprobado y actualizado llevan nombre, fechas de inicio y fin, ubicación, aforo y estado APROBADO. Cancelado lleva estado CANCELADO y motivo. No transportan contraseñas, JWT, cédulas, correos de asistentes ni contenido binario. Los ejemplos de `api/eventos.schema.json` describen el contrato propuesto y no son mensajes observados.

Para `evento.actualizado` se propone publicar la representación completa de los campos de lectura, en lugar de un parche dependiente de cambios anteriores. `evento.cancelado` invalida la disponibilidad del evento; no implica borrar el historial de inscripciones.

## Propuesta de entrega y recuperación

Se propone declarar una cola durable `srei.consulta.eventos`, enlazada con las tres claves, junto con el exchange durable y sin autoeliminación. El productor conserva una salida transaccional en su base para coordinar el cambio de negocio y la intención de publicación. Un proceso de envío reintenta esa salida hasta obtener confirmación y comprobar que el mensaje tuvo destino. Esto admite duplicados; no se promete exactamente una entrega.

La confirmación del publicador no prueba que el consumidor haya terminado. El consumidor confirma después de persistir su cambio. Ante pérdida de conexión, una entrega sin confirmar puede volver a recibirse: la aplicación debe reconocer `eventId` y controlar `versionEvento`. Fuente: https://www.rabbitmq.com/docs/confirms

Si consulta está caída, la conservación requiere una cola durable ya declarada y vinculada, mensajes persistentes y almacenamiento disponible; no basta el exchange ni un volumen por sí solos. Si la cola aún no existe, el publicador debe detectar mensajes sin ruta y conservar la salida para recuperación. La PoC mínima sin publicadores evita atribuir a ese escenario garantías que todavía no se probaron.

Para mensajes no procesables se propone una cola de fallos `srei.consulta.eventos.dlq` mediante un exchange `srei.eventos.dlx`. Los fallos transitorios usan reintentos acotados; los errores de esquema o negocio no se reencolan sin límite. La política de dead lettering debe existir y probarse: no es un comportamiento implícito de cualquier rechazo. Fuente: https://www.rabbitmq.com/docs/dlx

## Relación con las llamadas síncronas

Gateway conserva HTTP hacia los tres servicios; INT-01 mantiene su consulta HTTP y sus tiempos. INT-02 sigue siendo una validación de usuarios prevista, no una llamada implementada. JDBC sigue siendo síncrono dentro del servicio dueño de cada base. La nueva mensajería propaga cambios del dominio de eventos; no sustituye la autenticación JWT ni resuelve por sí sola los cupos.

La integración externa de imágenes de INT-03 no queda especificada por estos tres eventos: son cambios del evento académico, no órdenes de generación de imágenes. Su contrato y su ejecución permanecen fuera del alcance mínimo de esta PoC.

## Consecuencias

La lectura de consulta puede evolucionar con consistencia eventual sin exigir que eventos responda durante cada actualización. Se añaden broker, credenciales, volumen, topología, supervisión y lógica de repetición. Se acepta información temporalmente atrasada para lectura; no se usa esa decisión para prometer inscripciones correctas bajo partición sin un protocolo específico de cupos. StRS-006 exige además un disparador temporal y entrega de notificaciones: los tres eventos de cambio no acreditan por sí solos esa función.

## Verificación y alcance actual

La incorporación documental incluye tres ejemplos válidos y siete casos inválidos rechazados por JSON Schema con verificación de formatos. Este resultado solo comprueba el esquema. No se ejecutaron pruebas de publicación, consumo, reconexión, duplicados ni DLQ.

Cuando se incorpore el broker, la verificación operativa debe mostrar RabbitMQ saludable y el exchange `srei.eventos`, tipo topic, dentro del entorno integrado, además de contrastar durabilidad, permisos y versión de imagen. Esa verificación no se ejecutó en E2: el Compose conserva siete contenedores sin RabbitMQ y los resultados de la PoC corresponden al flujo HTTP.
