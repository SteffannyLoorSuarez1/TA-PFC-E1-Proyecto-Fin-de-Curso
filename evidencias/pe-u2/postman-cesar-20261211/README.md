# Evidencia de ejecución de Postman (César Macías)

- **Estudiante:** César Abrahan Macías Vásquez
- **Equipo local:** `Macias` (usuario de Windows `macias\klaus`, correspondiente a César Macías; en la ventana de Postman figura su workspace con nombre completo).
- **Fecha y hora visibles:** 12 de diciembre de 2026, `6:29:29 PM` – `6:30:04 PM` (`UTC-05:00`).

## Archivos

- `cesar-01-postman-runner.jpg`: corrida del Postman Runner contra el Gateway (`http://localhost:8000`) con las 5 peticiones y 13 aserciones aprobadas en `3 s 489 ms` (`GET 200`, `POST 201`, `PUT 200`, verificación en listado `200` y `PUT` sin token `401`).
- `cesar-02-terminal-contenedores.jpg`: terminal PowerShell en VS Code con `docker compose ps` (9 contenedores activos, los 8 de servicio/BD en estado `healthy` y Portainer activo) y la salida de `hostname; whoami; Get-Date` (`Macias`, `macias\klaus`, `6:29:29 PM`), sin credenciales ni tokens visibles.
- `SHA256SUMS`: huellas SHA-256 de las dos imágenes originales sin recortar ni modificar.

Nota: estas capturas reemplazan la toma inicial de la madrugada luego de rotar las claves de las cuentas de demostración para no exponer credenciales en las evidencias.
