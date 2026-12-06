# GA-TL-03: Diseño y documentación del API REST con OpenAPI 3

- **Estudiante:** Washington German Apunte Pazmiño
- **Materia:** Aplicaciones Distribuidas, UTEQ
- **Modalidad:** Individual
- **Proyecto:** Sistema de Registro de Eventos Interculturales (SREI)

## Propósito

En este taller diseñé y documenté el API REST de `servicio-eventos`, uno de los microservicios del SREI, con un contrato OpenAPI 3 (`openapi.yaml`). Ese archivo describe las rutas, los datos que recibe y devuelve cada una y los errores posibles, y así quien programa el servidor y quien lo consume trabajan con la misma definición. En el taller no se programa el backend: entregué el contrato, la captura de validación, la colección de Postman y un documento corto en LaTeX. Después usaré ese contrato para implementar el API en la PE-U2 y documentarlo en la entrega 2 del PFC (TA-PFC-E2).

## Microservicio documentado

`servicio-eventos` atiende el proceso de propuestas y eventos interculturales. El docente prepara un borrador y, al enviarlo, se crea una propuesta en estado PENDIENTE. El coordinador la revisa y la aprueba o la rechaza. Rechazar exige una observación, y el docente puede corregir la propuesta y reenviarla. Los estudiantes ven en el muro solo los eventos aprobados. Sin embargo, este contrato no incluye operaciones para editar un borrador ni para reenviar una propuesta rechazada: si se repite `POST /api/v1/propuestas` con el mismo borrador, el API devuelve la propuesta existente y no abre otra revisión. Por eso, corregir y reenviar queda fuera del alcance de este contrato.

Propuestas y eventos van en el mismo servicio porque forman parte de un mismo proceso. Así el envío se guarda en una sola transacción. Las cuentas de usuario y las inscripciones quedan en otros servicios (`servicio-usuarios` y `servicio-consulta`).

El flujo descrito sale del diseño FORM-TL-02. Es un diseño, y el repositorio del equipo no lo da por implementado por completo.

## Estructura del repositorio

```text
GA-TL-03-API-REST/
├── README.md
├── .gitignore
└── docs/
    ├── main.tex
    ├── main.pdf
    └── api/
        ├── openapi.yaml
        ├── validacion-swagger.png
        ├── SREI-servicio-eventos.postman_collection.json
        └── SREI-local.postman_environment.json
```

- `README.md`: guía del repositorio con el propósito, estructura, compilación y uso.
- `.gitignore`: evita subir archivos temporales que genera LaTeX al compilar.
- `docs/main.tex`: código fuente en LaTeX del documento del taller.
- `docs/main.pdf`: documento compilado en PDF.
- `docs/api/openapi.yaml`: contrato del API REST en OpenAPI 3.0.3.
- `docs/api/validacion-swagger.png`: captura de la validación del contrato sin errores en Swagger Editor.
- `docs/api/SREI-servicio-eventos.postman_collection.json`: colección de Postman con las 5 operaciones y sus 10 ejemplos guardados.
- `docs/api/SREI-local.postman_environment.json`: entorno de Postman con la dirección local del servidor y variables de prueba.

## Cómo compilar el documento

- **Compilador:** `pdflatex` (MiKTeX).
- **Archivo principal:** `docs/main.tex` (se compila desde la carpeta `docs`).
- **Clase y paquetes:** usa la clase `article` y los paquetes `inputenc`, `fontenc`, `lmodern`, `babel` (`spanish`), `geometry`, `booktabs`, `tabularx` y `hyperref`.
- **Bibliografía:** no usa `biblatex` ni `biber` porque el documento no tiene bibliografía.

Para generar `docs/main.pdf`, entra a la carpeta `docs` y ejecuta `pdflatex main.tex` dos veces seguidas:

```bash
cd docs
pdflatex main.tex
pdflatex main.tex
```

## Cómo ejecutar y usar

### Validar el contrato OpenAPI

El archivo `docs/api/openapi.yaml` usa **OpenAPI 3.0.3**, define **5 operaciones** y apunta al servidor `http://localhost:8080`.

1. Abre [https://editor.swagger.io](https://editor.swagger.io) en el navegador.
2. Haz clic en **File > Import file** y selecciona `docs/api/openapi.yaml`.
3. Comprueba en el panel derecho que las 5 rutas carguen sin errores.

### Usar la colección en Postman

1. Abre Postman y haz clic en **Import**.
2. Importa los archivos `docs/api/SREI-servicio-eventos.postman_collection.json` y `docs/api/SREI-local.postman_environment.json`.
3. En la esquina superior derecha, selecciona el entorno **SREI - local**.
4. Abre cada petición para revisar los **10 ejemplos guardados** (respuestas de éxito y error hechas a partir del contrato).
5. Como en este taller no hay un servidor activo en `http://localhost:8080`, presionar **Send** da un error de conexión esperado.

## Declaración de IA

La declaración completa está en la sección final de `docs/main.pdf` (y en `docs/main.tex`).

En este taller usé **Claude Sonnet 5.5** como apoyo para:

- Explicarme el enunciado, la rúbrica y los pasos de trabajo, y diagnosticar errores puntuales (el archivo `main.tex.txt`, el entorno de Postman vacío y el `git pull` sin internet).
- Guiarme en el uso de Git, la validación del contrato y la estructura del documento en LaTeX.
- Revisar mis textos (`README.md` y `main.tex`), mis archivos y mis capturas para señalar errores sin reescribirlos.

El contrato (`openapi.yaml`), las peticiones de Postman y los 10 ejemplos guardados los creé yo a partir del contrato. Verifiqué todo el trabajo validando `openapi.yaml` en Swagger Editor sin errores, comprobando que los ejemplos coincidieran con los esquemas del contrato y revisando cada parte para poder explicar y defender el diseño.

## Ubicación en el repositorio del PFC

Una copia de este trabajo está dentro del repositorio grupal del Proyecto Fin de Curso (`TA-PFC-E1-Proyecto-Fin-de-Curso`) en la carpeta:

`individual/washington-apunte/`