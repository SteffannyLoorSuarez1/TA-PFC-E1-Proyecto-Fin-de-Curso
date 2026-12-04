# Base del contrato REST de E2 (J2)

Responsable: Jordan Loor. El archivo `openapi.yaml` inicia el contrato de la
entrega 2; todavía no es la especificación completa de SREI.

## Alcance de este incremento

- Servidor `http://localhost:8000`, único punto de entrada por el Gateway.
- JWT Bearer obligatorio por defecto. Al agregar login, refresco y registro
  público, Steffanny debe indicar `security: []` en esas operaciones.
- `GET /api/v1/eventos`, con los campos de negocio del evento de prueba de E1.
- Paginación propia: `contenido`, `pagina`, `tamanio`, `totalElementos` y
  `totalPaginas`. `page` empieza en 0; `size` vale 10 por defecto y acepta 1 a 50.
- Ordenamiento por `id` o `nombre`; al ordenar por nombre, el desempate es por id.
- Errores compartidos en `application/problem+json`, con `errores[]` en los 400.
- Bloques delimitados por comentarios para que cada integrante agregue sus
  rutas y esquemas sin duplicar `paths` ni `components`.

El GET no lleva cuerpo de solicitud. Sus ejemplos son ilustrativos y no son
capturas ni resultados de pruebas. El campo `datoPrueba` pertenece al esqueleto
de E1 y no se incluye en la respuesta de negocio propuesta para v1.

El código actual conserva `/api/eventos/prueba`: este commit no implementa
paginación, JWT ni Gateway. La comparación del contrato con la PoC se hará
cuando esos componentes estén implementados. El 429 describe el comportamiento
previsto si se incorpora el limitador; no afirma que ya exista.

## Validación

Desde la raíz del repositorio, con Node.js y npm disponibles:

```powershell
npx --yes @redocly/cli@2.87.0 lint api/openapi.yaml
```

El comando valida referencias, operaciones y ejemplos del contrato. Una
advertencia sobre la licencia requiere una decisión del equipo; no se añade
una licencia sin su autorización. La validación estática no demuestra que el
API responda ni sustituye las pruebas a través del Gateway.

## Pendiente para cerrar el contrato completo

Jordan amplía las rutas de eventos; Washington agrega servicio-consulta y
Steffanny agrega servicio-usuarios. Los prefijos y puertos se contrastan con
`docs/adr/ADR-003-descomposicion.md`.
El catálogo de estados, los filtros y los permisos por rol todavía necesitan
quedar acordados antes de definir sus restricciones en el contrato.

## Procedencia y asistencia de IA

La base sigue el reparto TA-PFC-E2 del Grupo ALL, el ADR-003 presente en este
repositorio y los campos de `EventoController` de E1. Se utilizó Codex para
revisar esos archivos, redactar esta base y ejecutar la validación estática.
No se generaron evidencias de sesiones, pruebas de ejecución ni revisiones
humanas. Jordan debe revisar el cambio y registrar esta asistencia en la
declaración acumulativa de IA de la entrega 2.
