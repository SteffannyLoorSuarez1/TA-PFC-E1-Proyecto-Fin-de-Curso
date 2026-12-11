# B2 - recuperación ante fallos

## Objetivo e hipótesis previa

La hipótesis y el protocolo del informe están en `docs/secciones/pe-u2-b2-protocolo.tex`, preparados antes del ensayo de esta sesión. Se espera que, con la base detenida, el GET responda 5xx en las cinco repeticiones y que el servicio recupere salud y HTTP 200 en un máximo de 90 s tras terminar la JVM. Esa cifra es una meta a contrastar, no un resultado observado. El límite operativo de espera del script es 180 s y permite registrar recuperaciones que superen la meta.

## Entorno y comprobación inicial

Ejecutar desde la raíz con Python 3 y Docker Compose v2. Actuar exclusivamente sobre `srei-pe-u2-alm`; el script verifica las etiquetas de proyecto de los contenedores. No borrar volúmenes ni ejecutar B1/B3 simultáneamente. Registrar CPU, RAM, recursos de Docker Desktop, alimentación, procesos concurrentes y versiones. `entorno.json` conserva el commit, los argumentos, el tipo de sesión y una copia con hash del archivo de hipótesis; no sustituye los datos manuales de entorno.

El GET del contrato es público: no exige token. `B2_TOKEN` es opcional para una consulta protegida y nunca se almacena. Un 401/403 impide continuar. El script registra diez consultas de calentamiento, separadas 250 ms, y exige que sean 2xx. Un error de línea base se conserva y se diagnostica antes de medir; no se cuenta como un fallo inducido de B2.

## Ejecución

Comprobar primero `docker compose ps` y la URL efectiva de `.env`. En este equipo el Gateway usa 18000. Usar un directorio nuevo en cada ejecución.

Ensayo técnico de una repetición, separado de las cinco definitivas:

```powershell
python experimentos/b2_recuperacion.py --ensayo --hipotesis docs/secciones/pe-u2-b2-protocolo.tex --url "http://127.0.0.1:18000/api/v1/eventos?pagina=1&tamano=10" --salida .ensayos/b2-ensayo-01
```

Después de validar el ensayo y registrar la hipótesis previa, la sesión definitiva utiliza:

```powershell
python experimentos/b2_recuperacion.py --repeticiones 5 --observacion-bd 30 --observacion-recuperacion 30 --hipotesis docs/secciones/pe-u2-b2-protocolo.tex --url "http://127.0.0.1:18000/api/v1/eventos?pagina=1&tamano=10" --salida data/b2-sesion-01
```

En cada repetición se registra la consulta base, se detiene PostgreSQL, se esperan 20 s y se observan HTTP y salud. Después se inicia la base, se espera salud y restauración HTTP, conservando todos los sondeos en `http-restauracion.jsonl`. La base detenida se registra como `exited`; la salud anterior del contenedor no se interpreta como si siguiera en ejecución. El microservicio puede conservar temporalmente `healthy` según el intervalo y los reintentos del healthcheck; se registra lo observado.

La recuperación automática del microservicio se provoca con `docker exec <id> kill -TERM 1`, una terminación controlada de la JVM. No se presenta como una caída abrupta por SIGKILL. Se comprueba el incremento de `RestartCount`, salud y HTTP 2xx; si no ocurren dentro del límite, la sesión aborta y se conserva. `docker stop` no se usa para ese paso porque una parada manual desactiva la política de reinicio. PID 1 tiene tratamiento especial de señales en Linux; por eso el método se valida en el ensayo.

El cronómetro comienza antes del comando y termina tras observar reinicio, salud y restauración HTTP. Incluye la latencia del comando y el sondeo de 250 ms más las consultas Docker/HTTP. No se afirma que esta duración sea exclusivamente tiempo de arranque de Java.

## Evidencia e interpretación

No editar ni sobrescribir CSV o sesiones incompletas. El marcador COMPLETADO distingue ensayo y ejecución definitiva; el ensayo no acredita cinco repeticiones. Tras completar y revisar los datos definitivos, generar SHA256SUMS con `experimentos/sellar_csv.py`; César aporta `analysis/analizar_b2.py`. Registrar e interpretar respuestas y salud reales, y comprobar si se cumple la hipótesis, incluidos casos que superen 90 s. Tomar capturas personales de la caída y recuperación con usuario, equipo, fecha y hora.

El script inicia de nuevo PostgreSQL en `finally`. Si se interrumpe el proceso o el equipo, comprobar manualmente `docker compose ps` y recuperar el entorno. Las conexiones del pool, el límite del Gateway, la carga del equipo, el arranque en frío y los intervalos de salud son amenazas a registrar; un 504 previo no prueba por sí solo cuál es su causa.

Fuentes técnicas del método: [políticas de reinicio de Docker](https://docs.docker.com/engine/containers/start-containers-automatically/) y [señales de PID 1 en Linux](https://man7.org/linux/man-pages/man7/pid_namespaces.7.html). Estas notas no sustituyen la bibliografía IEEE del informe.

## Capturas durante la sesión definitiva

Se fijan ventanas iguales de 30 s en las cinco repeticiones: una después de registrar la respuesta con BD detenida y otra después de registrar la recuperación del servicio. La primera prolonga la detención de la BD después de la muestra HTTP a los 20 s; la segunda ocurre después de cerrar el cronómetro de recuperación. Estas ventanas no se suman al tiempo de recuperación del microservicio. Se conserva su duración en entorno.json.

El terminal observador lee el CSV y el estado real de los tres contenedores cada 3 s más el tiempo de las llamadas a Docker. No envía peticiones HTTP adicionales. Debe mantenerse abierto durante las cinco repeticiones para conservar la misma carga de observación. Sus datos se rotulan como registros CSV y muestran el instante original de cada muestra; no se presentan como peticiones nuevas.
