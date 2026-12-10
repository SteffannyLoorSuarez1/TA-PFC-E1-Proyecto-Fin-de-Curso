# GA-TL-04 — Transferencia del taller 0.2.0 al PFC

Este directorio contiene una copia del taller individual preparado por Jordan
Josue Loor Suárez en [GA-TL-04-SREI](https://github.com/jloors13/GA-TL-04-SREI).
Los entregables se trasladan al repositorio del PFC para cumplir el destino
`docs/api/` establecido en el punto 4 de la consigna. El contrato, Postman y la captura conservan la versión original 0.2.0.
El informe recibe correcciones documentales, registradas por separado de
las huellas de la transferencia original.

## Evidencia del trabajo previo

| Commit de origen | Fecha de autoría registrada en Git | Trabajo |
| --- | --- | --- |
| [a6e1a81](https://github.com/jloors13/GA-TL-04-SREI/commit/a6e1a81cd54e48b570d11148fba1b7117b369598) | 3 de diciembre de 2026, 23:07:34 -05:00 | Contrato inicial y documentación. |
| [25a5cc8](https://github.com/jloors13/GA-TL-04-SREI/commit/25a5cc8ed99060a73142b05e33681f7d38f0fcd4) | 4 de diciembre de 2026, 22:02:31 -05:00 | Contrato 0.2.0, Postman, documentos y evidencia. |

Las fechas anteriores proceden del historial Git del repositorio individual.
El historial original se consulta en los enlaces de los commits. La
incorporación al PFC se integró mediante el PR #22 el 4 de diciembre de 2026
a las 23:28:19 (Ecuador); commit 9b6f61195d082065e907d2815061558e706e5ad2.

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
- `../ga-tl-04.tex` y `../ga-tl-04.pdf`: documento técnico de dos páginas,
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

La versión actual de E2 ya incorpora las operaciones del taller. El archivo
`api/openapi.yaml` es la referencia para implementar y consumir E2; el archivo
`docs/api/openapi.yaml` conserva el diseño del taller y permite interpretar su
captura y ejemplos originales. No deben intercambiarse sus entornos ni sus
formatos de respuesta. Estas correcciones documentales no modifican ninguno
de los contratos ni presentan la captura 0.2.0 como validación de E2.

## Compilación del informe GA-TL-04

Requiere XeLaTeX (MiKTeX o TeX Live), Biber, Times New Roman y los paquetes
`geometry`, `fontspec`, `babel` con español, `booktabs`, `tabularx`, `array`,
`hyperref`, `csquotes`, `xurl`, `biblatex` y el estilo `biblatex-ieee`. Desde la raíz del repositorio:

```powershell
cd docs
xelatex -interaction=nonstopmode -halt-on-error ga-tl-04.tex
biber ga-tl-04
xelatex -interaction=nonstopmode -halt-on-error ga-tl-04.tex
xelatex -interaction=nonstopmode -halt-on-error ga-tl-04.tex
```

El archivo principal es `docs/ga-tl-04.tex`, con bibliografía en
`docs/ga-tl-04.bib`; el resultado es `docs/ga-tl-04.pdf`.

## Estado

- [x] Copia local de los entregables originales con huellas coincidentes.
- [x] Enlaces a la preparación y al historial del repositorio individual.
- [x] Contrato base de E2 conservado.
- [x] Transferencia publicada e integrada en el PFC: [PR #22](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/22).
- [x] Entrega en SGA el 4 de diciembre de 2026, según confirmación de Jordan.

La entrega en SGA se registra por confirmación del estudiante; no constituye
una inspección del comprobante ni acredita por sí sola la revisión técnica personal.


## Uso de inteligencia artificial

Se utilizaron ChatGPT 6.1 Astra y Codex GPT 6.1 Sol para revisiones, correcciones y sugerencias de estructura y contenido técnico incorporadas al contrato OpenAPI y a las secciones de diseño, trazabilidad y referencias del informe, así como para verificar los ejemplos de Postman.
