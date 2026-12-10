# Contrato de PE-U2: FORM-TL-03, equipo ALM

`openapi.yaml` contiene el contrato v1.0.0 del taller grupal FORM-TL-03. Fuente: [PFC-SREI-API-ALM, commit ad337d7](https://github.com/Washinton-Apunte/PFC-SREI-API-ALM/blob/ad337d724f0a38d08d24c791b2275e51840d4acb/docs/api/openapi.yaml).

La copia local agrega la cabecera Location a la respuesta 201 de POST /api/v1/propuestas. `procedencia-form-tl-03.json` identifica la fuente, el ajuste y las huellas. Las rutas principales de la practica son GET /api/v1/eventos, POST /api/v1/borradores y PUT /api/v1/eventos/{id}.

El contrato individual GA-TL-04 v0.2.0 y los archivos que lo acompañaban se conservan sin cambios en [individual/jordan-loor/ga-tl-04-api](../../individual/jordan-loor/ga-tl-04-api/). El documento del taller sigue en docs/ga-tl-04.tex y docs/ga-tl-04.pdf. El contrato api/openapi.yaml sigue siendo el historico de E2; no es la referencia de PE-U2.

La coleccion Postman de GA-TL-04 conservada en esta carpeta corresponde al taller anterior; su nombre SREI.postman_collection.json no la convierte en las pruebas de PE-U2. El contrato publicado en el taller usa puerto 8080 como servidor previsto. El Gateway local de PE-U2 usa el puerto indicado en .env; al probar mediante el Gateway se debe seleccionar ese servidor sin cambiar rutas ni esquemas.
