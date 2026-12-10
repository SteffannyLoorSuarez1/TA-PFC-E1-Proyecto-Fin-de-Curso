# B1 - protocolo de comparación de imágenes

## Propósito y condiciones

Comparar una imagen de una etapa que conserva Maven/JDK con una multietapa que ejecuta el mismo JAR en JRE. Ambos Dockerfiles compilan las mismas fuentes, usan usuario sin privilegios, ejecutan la misma clase Java de comprobación HTTP y consultan la misma base local. Los Dockerfiles experimentales están en `experimentos/b1/`; no sustituyen el Dockerfile de producción ni alteran la autoría de la plantilla histórica.

El equipo registra antes de la medición su hipótesis con dirección y valor esperado. Un ejemplo de estructura es «se espera que [métrica] cambie [dirección y magnitud] porque [mecanismo]»; la hipótesis efectiva debe corresponder a lo que acuerden y comprendan los integrantes.

## Ejecución

Requiere Python 3, Docker Desktop con contenedores Linux, Compose, conexión a Maven Central y el proyecto PE-U2 activo. Ejecutar desde la raíz del PFC. El `.env` es local y no se copia a las imágenes.

Ensayo técnico, que no completa las repeticiones académicas:

```powershell
python experimentos/b1_imagenes.py --ensayo --repeticiones 1 --salida .ensayos/b1-ensayo-nuevo
```

Medición definitiva: añadir `--hipotesis` con el texto previo del equipo y usar al menos tres repeticiones. Usar un directorio nuevo bajo `data/` por sesión. El programa rechaza sobrescribir una sesión; conservar también los intentos incompletos y explicar por qué se repitieron.

La secuencia alterna el orden single/multi entre repeticiones. Por cada variante:

1. Construye con `--no-cache` sobre fuentes originales. Registra tiempo y tamaño local de la imagen en bytes.
2. Inicia un contenedor temporal sin puertos publicados, conectado únicamente a la red de su base. Mide desde antes de `docker run` hasta observar health=healthy. Registra logs y elimina solo ese contenedor temporal.
3. Añade un comentario Java, sin efecto funcional, exclusivamente en la copia temporal. Construye sin `--no-cache` y registra el tiempo con caché tras el cambio. La copia temporal se descarta al finalizar.

Las imágenes oficiales se descargan antes de las mediciones y se fijan por digest para toda la sesión. Se conserva el commit y las huellas de las fuentes locales porque los cambios aún no comprometidos también forman parte del estado real. Los resultados no se atribuyen solamente al commit cuando hay cambios locales.

## Análisis y verificación

Instalar las dependencias del análisis según `analysis/requirements.txt` en un entorno local. Para datos definitivos, generar primero SHA256SUMS:

```powershell
python experimentos/sellar_csv.py data/b1-sesion
python analysis/analizar_b1.py data/b1-sesion --salida analysis/resultados-b1-sesion
```

Para un ensayo, usar `--permitir-ensayo` y escribir los resultados bajo `.ensayos/`, no mezclarlos con la entrega definitiva. Se generan resumen CSV, tabla LaTeX (requiere booktabs), gráficos PNG y procedencia. El análisis verifica secuencia completa, ausencia de duplicados, valores positivos y finitos, salud de arranques y, en sesiones definitivas, el hash del CSV. No interpreta automáticamente el cumplimiento de la hipótesis.

## Entorno y amenazas a la validez

Registrar CPU, RAM del host, recursos asignados a Docker Desktop, alimentación, modo energético, sesión, procesos concurrentes y criterio de calentamiento. `entorno.json` registra información de Docker, sistema, imágenes y fuentes, pero no sustituye estos datos del protocolo.

El ensayo utiliza la base y los otros servicios activos de PE-U2: su consumo es una amenaza a controlar. Las variantes usan el mismo código y healthcheck, pero la monoetapa usa la base Maven/JDK y la multietapa JRE Alpine; distribución, bibliotecas, runtime y herramientas son factores conjuntos del empaquetado, por lo que no se atribuye toda diferencia de arranque exclusivamente al número de etapas. El sondeo de salud usa Java en ambas variantes e introduce carga adicional; su intervalo es 1 s más la latencia de inspección y ejecución.

`--no-cache` no vacía cachés del sistema operativo ni del registro. El tiempo de compilación incorpora descargas Maven de esa construcción, por lo que la red y Maven Central pueden influir; se conservan logs para explicarlo. La descarga inicial de las imágenes base queda fuera. El tamaño informado es Size de Docker image inspect, no transferencia comprimida de un registro. Los builds usan `-DskipTests`: construir no demuestra que las pruebas del servicio hayan pasado.

No ejecutar B1 simultáneamente con B2/B3. Las mediciones solo se presentan como definitivas después de completar el protocolo, comprobar fuentes e interpretar los datos reales. Las capturas personales se toman durante las ejecuciones por cada integrante; los registros del script no las sustituyen.
