# GA-TL-04 — Transferencia del taller 0.2.0 al PFC

Este directorio contiene una copia del taller individual preparado por Jordan
Josue Loor Suárez en [GA-TL-04-SREI](https://github.com/jloors13/GA-TL-04-SREI).
Los entregables se trasladan al repositorio del PFC para cumplir el destino
`docs/api/` establecido en el punto 4 de la consigna. El contenido del contrato,
Postman, documento técnico y captura se conserva sin modificaciones.

## Evidencia del trabajo previo

| Commit de origen | Fecha de autoría registrada en Git | Trabajo |
| --- | --- | --- |
| [a6e1a81](https://github.com/jloors13/GA-TL-04-SREI/commit/a6e1a81cd54e48b570d11148fba1b7117b369598) | 3 de diciembre de 2026, 23:07:34 -05:00 | Contrato inicial y documentación. |
| [25a5cc8](https://github.com/jloors13/GA-TL-04-SREI/commit/25a5cc8ed99060a73142b05e33681f7d38f0fcd4) | 4 de diciembre de 2026, 22:02:31 -05:00 | Contrato 0.2.0, Postman, documentos y evidencia. |

Las fechas anteriores proceden del historial Git del repositorio individual.
El historial original se consulta en los enlaces de los commits. La futura
incorporación al PFC corresponde a una transferencia de ese trabajo previo.

`procedencia-transferencia.json` conserva los identificadores completos,
fechas registradas y huellas SHA-256 de los ocho archivos copiados. Las copias
se comprobaron byte a byte mediante sus huellas frente a la copia local limpia
del commit `25a5cc8`.

## Entregables

- `openapi.yaml`: contrato OpenAPI 3.0.3, versión 0.2.0; seis operaciones.
- `SREI.postman_collection.json`: colección exportada desde Postman, seis
  peticiones y 34 respuestas de ejemplo.
- `SREI.postman_environment.json`: URL de referencia `http://localhost:8080`
  y `token` vacío.
- `validacion-swagger.png`: captura del mismo contrato 0.2.0, con fecha y hora
  visibles; no ha sido editada.
- `validacion-local.json`: comprobaciones realizadas durante la preparación
  original, conservadas con su procedencia.
- `../ga-tl-04.tex` y `../ga-tl-04.pdf`: documento técnico original de dos páginas,
  con justificación, trazabilidad, aportes y declaración de IA.
- `../caratula-ga-tl-04.tex` y `../caratula-ga-tl-04.pdf`: carátula de una página,
  con el enlace actualizado al repositorio del PFC.

Al conservar el contrato y sus ejemplos, la transferencia no cambia el objeto
que se validó en Swagger y se revisó y exportó en Postman. La carátula es la
excepción documental: se actualizó su URL para identificar el repositorio destino.

## Relación con E2

`api/openapi.yaml` sigue siendo la base de E2 existente en el PFC y conserva su
contenido. El taller 0.2.0 utiliza calendario público, `pagina/limite`, URL de
referencia 8080 y errores con `codigo/mensaje/detalles/trazaId`. La base E2 usa
Gateway 8000, JWT en el listado, `page/size/sort` y Problem Details.

Esta transferencia documental conserva el taller ya realizado. La conciliación
de esas diferencias para la implementación de E2 requiere una integración
posterior. La adaptación experimental 0.3.0 quedó respaldada fuera de este
repositorio y no sustituye los entregables transferidos.

## Estado

- [x] Copia local de los entregables originales con huellas coincidentes.
- [x] Enlaces a la preparación y al historial del repositorio individual.
- [x] Contrato base de E2 conservado.
- [ ] Commit y publicación de la transferencia en el PFC, cuando se autoricen.
- [ ] Revisión del estudiante y entrega en SGA.
- [ ] Respuesta a la retroalimentación real del docente cuando exista.

El trabajo se preparó con asistencia de ChatGPT (GPT 6.1 Astra), declarada en el documento
técnico. Esta nota acredita la procedencia documental; la valoración de autoría
y cumplimiento corresponde al docente.
