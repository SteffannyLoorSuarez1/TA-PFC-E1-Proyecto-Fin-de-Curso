# B2 - recuperación ante fallos

Ejecutar desde la raíz del repositorio con Python 3 y Docker Compose v2. Este script es nuevo para PE-U2; todavía no se ha validado contra el sistema real.

Antes de medir:
- Formular y registrar la hipótesis con su dirección y valor esperado.
- Registrar CPU, RAM, Docker Desktop, recursos asignados a Docker, sesión, calentamiento y procesos concurrentes. entorno.json registra automáticamente sistema, máquina, Python, Docker, Compose y commit; no sustituye esos datos adicionales.
- Levantar el sistema y comprobar la consulta GET elegida y su dependencia real de PostgreSQL.
- Obtener un JWT válido. Guardarlo solo en la variable local B2_TOKEN. Su vigencia debe cubrir la sesión; un 401/403 aborta la ejecución.

Ejemplo PowerShell, una vez cargado el token válido en $token:

```powershell
$env:B2_TOKEN = $token
python experimentos/b2_recuperacion.py --url http://localhost:8000/api/v1/eventos --salida data/b2-sesion-01
Remove-Item Env:B2_TOKEN
```

La sesión realiza cinco repeticiones. En cada una registra una consulta inicial, detiene PostgreSQL, espera 20 s y observa respuesta HTTP y salud; después inicia la base, espera salud y repite la consulta. Para medir recuperación automática del microservicio intenta terminar PID 1 desde docker exec, comprueba RestartCount y espera healthy. No usa docker stop para ese segundo fallo: una parada manual inhibe el reinicio automático. La compatibilidad de la señal con la imagen y sus permisos debe comprobarse en un ensayo previo; el script aborta si no observa un reinicio real. No se presenta ese aborto como recuperación satisfactoria.

El tiempo de recuperación empieza antes del comando de fallo e incluye su latencia; termina al observar contador incrementado y healthy. La resolución de sondeo es aproximadamente 250 ms más la duración de docker inspect. Los CSV conservan cuerpos HTTP, estados y tiempos observados. Una espera fija de 20 s tras parar la base es una condición del protocolo, no garantiza un estado unhealthy: se registra lo observado y se interpreta según los intervalos reales del healthcheck.

El directorio de salida debe ser nuevo. Una sesión incompleta se conserva; repetir en otro directorio. No modificar CSV. Tras la revisión de los datos definitivos se generará SHA256SUMS y se añadirán tablas y gráficos mediante el script de análisis. No hay todavía resultados ni hashes definitivos de PE-U2.

El ensayo detiene servicios reales del Compose seleccionado. Usar exclusivamente el entorno local de práctica, sin otras sesiones dependientes. El script vuelve a iniciar PostgreSQL en un bloque finally; una interrupción del proceso o del equipo puede requerir recuperación manual. No elimina volúmenes.
