# Evidencia de ejecución de Postman (César Macías)

- **Estudiante:** César Abrahan Macías Vásquez
- **Equipo local:** `Macias` (usuario de Windows `macias\klaus`, correspondiente a César Macías; en la ventana de Postman figura su workspace con nombre completo).
- **Fecha y hora visibles:** 12 de diciembre de 2026, `12:04 AM` – `12:05:06 AM` (`UTC-05:00`).

## Archivos

- `cesar-01-postman-runner.jpg`: corrida del Postman Runner contra el Gateway (`http://localhost:8000`) con las 5 peticiones y 13 aserciones aprobadas (`GET 200`, `POST 201`, `PUT 200`, verificación en listado `200` y `PUT` sin token `401`).
- `cesar-02-terminal-contenedores.jpg`: terminal PowerShell con los 9 contenedores `Healthy`, la actualización de roles en `db-usuarios` y la salida de `hostname; whoami; Get-Date`.
- `SHA256SUMS`: huellas SHA-256 de las dos imágenes originales sin recortar ni modificar.

Nota: en la corrida previa de las `12:03:12 AM`, `POST /api/v1/borradores` respondió `504` (`2940 ms`) por arranque en frío; al reintentar con `Rerun` pasaron las 5 peticiones y las 13 aserciones.
