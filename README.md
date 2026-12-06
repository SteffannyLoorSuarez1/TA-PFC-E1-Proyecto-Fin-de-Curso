# SREI — Sistema de Registro de Eventos Interculturales

Repositorio del Proyecto Fin de Curso (PFC) de Aplicaciones Distribuidas.
Primera entrega: **TA-PFC-E1 — Propuesta y análisis del sistema distribuido**.

## GA-TL-04 — Taller OpenAPI: procedencia y transferencia

El taller individual de Jordan Josue Loor Suárez se preparó inicialmente en
[GA-TL-04-SREI](https://github.com/jloors13/GA-TL-04-SREI).
Los entregables de la versión **0.2.0** se copian a este repositorio del PFC
para ubicarlos en las carpetas indicadas en la consigna. Esta transferencia
conserva el contenido del contrato, Postman, documento técnico y captura.

El trabajo previo puede verificarse en los commits originales:

- [a6e1a81 — Inicio del contrato, 3 de diciembre de 2026](https://github.com/jloors13/GA-TL-04-SREI/commit/a6e1a81cd54e48b570d11148fba1b7117b369598).
- [25a5cc8 — Contrato, Postman, documentos y evidencia, 4 de diciembre de 2026](https://github.com/jloors13/GA-TL-04-SREI/commit/25a5cc8ed99060a73142b05e33681f7d38f0fcd4).

Estos enlaces identifican la preparación individual y permiten consultar
sus fechas y autoría en el repositorio de origen. La posterior incorporación
al PFC se registra como transferencia documental.

- [Contrato del taller](docs/api/openapi.yaml).
- [Colección Postman](docs/api/SREI.postman_collection.json) y
  [entorno](docs/api/SREI.postman_environment.json).
- [Captura de Swagger con fecha y hora](docs/api/validacion-swagger.png).
- [Documento técnico de dos páginas](docs/ga-tl-04.pdf) y
  [fuente LaTeX](docs/ga-tl-04.tex).
- [Carátula SGA con enlace al PFC](docs/caratula-ga-tl-04.pdf).
- [Detalle y verificación de procedencia](docs/api/README.md).

La transferencia se integró mediante el [PR #22](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/pull/22)
el 4 de diciembre de 2026 a las 23:28:19 (Ecuador), con el commit
[`9b6f611`](https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/commit/9b6f61195d082065e907d2815061558e706e5ad2).
`docs/api/openapi.yaml` conserva el taller 0.2.0 y su evidencia original;
`api/openapi.yaml` contiene la evolución para E2. Sus diferencias y el orden
de compilación del informe del taller se explican en [docs/api/README.md](docs/api/README.md).

## Datos de la entrega

| Campo | Detalle |
|---|---|
| Universidad | Universidad Técnica Estatal de Quevedo (UTEQ) |
| Facultad | Ciencias de la Computación |
| Carrera | Software |
| Asignatura | Aplicaciones Distribuidas (ISR-701) |
| Docente | Ing. Gleiston Cicerón Guerrero Ulloa, PhD |
| Periodo académico | SPA 2026–2027 |
| Nivel y paralelo | Séptimo nivel, paralelo B |
| Grupo | ALL |
| Fecha de entrega | 22 de noviembre de 2026 |

## Video de la entrega

Enlace al video: https://github.com/SteffannyLoorSuarez1/TA-PFC-E1-Proyecto-Fin-de-Curso/edit/main/README.md

## Equipo

| Integrante | Rol | Nombre que aparece en los commits |
|---|---|---|
| Washington Germán Apunte Pazmiño | Arquitecto y Responsable de Calidad | `Washinton-Apunte` |
| Jordan Josue Loor Suárez | Responsable de Requisitos y Documentación | `jloors13` |
| Steffanny del Rocío Loor Suárez | Líder de Desarrollo | `STEFFANNY DEL ROCIO LOOR SUAREZ` |

## Descripción

El Sistema de Registro de Eventos Interculturales (SREI) está orientado al registro y consulta de eventos interculturales. El SREI original es una aplicación web en capas: un frontend Angular 21 y un único backend Spring Boot con una base de datos PostgreSQL. En este proyecto se reorganiza como un sistema distribuido.

Para esta entrega se desarrolló un prototipo con dos servicios independientes que intercambian información mediante REST sobre HTTP.

## Arquitectura

La decisión está en [ADR-001](docs/adr/ADR-001-estilo.md): SREI se divide en tres servicios Spring Boot con Java 21, y cada uno guarda sus datos en su propia base PostgreSQL, sin entrar a la base de otro. La aplicación web en Angular 21 llama a los servicios por REST/HTTPS. Entre servicios la comunicación es REST/HTTP síncrona, como se decide en [ADR-002](docs/adr/ADR-002-comunicacion.md). La generación de imágenes depende de un servicio de IA externo.

| Contenedor | Puerto | Qué hace | Estado en E1 |
|---|---|---|---|
| servicio-eventos | 8080 | Maneja los eventos y su estado | Implementado, con datos de prueba |
| servicio-consulta | 8081 | Atiende las consultas y le pide los datos a servicio-eventos. En E2 pasa a manejar las inscripciones | Implementado, con datos de prueba |
| servicio-usuarios | — | Usuarios, roles e inicio de sesión | Previsto |
| Aplicación web (Angular 21) | — | Interfaz para los usuarios | Prevista (INT-04 a INT-06) |
| Bases PostgreSQL | — | Una por servicio | Previstas (INT-07 a INT-09) |
| Servicio de IA | — | Generación de imágenes (externo) | Previsto (INT-03) |

Los diagramas C4 están en `docs/diagramas/`: [contexto](docs/diagramas/c4-contexto.pdf) (nivel 1) y [contenedores](docs/diagramas/c4-contenedores.pdf) (nivel 2). En el de contenedores, las líneas continuas son lo implementado y las discontinuas lo previsto.

### Integraciones

| ID | Origen → destino | Protocolo | Estado |
|---|---|---|---|
| INT-01 | servicio-consulta → servicio-eventos | REST/HTTP, síncrona | Implementado y probado |
| INT-02 | servicio-consulta → servicio-usuarios | REST/HTTP | Previsto |
| INT-03 | servicio-eventos → servicio de IA | HTTPS/REST | Previsto |
| INT-04 | Aplicación web → servicio-eventos | REST/HTTPS | Previsto |
| INT-05 | Aplicación web → servicio-consulta | REST/HTTPS | Previsto |
| INT-06 | Aplicación web → servicio-usuarios | REST/HTTPS | Previsto |
| INT-07 | servicio-eventos → base de eventos | JDBC | Previsto |
| INT-08 | servicio-consulta → base de inscripciones | JDBC | Previsto |
| INT-09 | servicio-usuarios → base de usuarios | JDBC | Previsto |

El detalle de cada integración está en la sección 4 del informe.

## Servicios implementados

| Servicio | Carpeta | Puerto | Función |
|---|---|---|---|
| Servicio de eventos | `src/servicio-eventos/` | 8080 | Proporciona información de un evento de prueba. |
| Servicio de consulta | `src/servicio-consulta/` | 8081 | Consulta al servicio de eventos y utiliza su respuesta. |

Ambos usan Spring Boot 4.1.3 y Java 21. La comunicación es síncrona, por lo que el servicio de consulta realiza una petición HTTP y espera la respuesta del servicio de eventos.

## Requisitos para ejecutar el prototipo

- Java 21 (JDK).
- Una terminal PowerShell en Windows.
- Conexión a Internet para descargar las dependencias de Maven durante la primera ejecución.
- Puertos 8080 y 8081 disponibles.

Cada servicio incluye Maven Wrapper (`mvnw.cmd`), por lo que no es necesario instalar Maven por separado.

## Ejecución

Los servicios deben ejecutarse en dos terminales diferentes.

### 1. Iniciar el servicio de eventos

Desde la raíz del repositorio:

```powershell
cd src/servicio-eventos
.\mvnw.cmd spring-boot:run
```

El servicio debe iniciar en el puerto 8080.

### 2. Iniciar el servicio de consulta

Abrir otra terminal y, desde la raíz del repositorio, ejecutar:

```powershell
cd src/servicio-consulta
.\mvnw.cmd spring-boot:run
```

El servicio debe iniciar en el puerto 8081.

Ambas terminales deben mantenerse abiertas mientras se realizan las pruebas. En Linux o macOS se usa `sh mvnw spring-boot:run` dentro de cada carpeta.

## Comprobación de funcionamiento

Abrir una tercera terminal PowerShell.

### Consultar directamente al proveedor

```powershell
Invoke-RestMethod "http://localhost:8080/api/eventos/prueba" | ConvertTo-Json
```

La respuesta contiene un evento de prueba con los siguientes datos:

- ID: `1`
- Nombre: `Festival Intercultural de Prueba`
- Ubicación: `Quevedo`
- Estado: `PROGRAMADO`
- `datoPrueba`: `true`

### Comprobar la comunicación entre servicios

```powershell
Invoke-RestMethod "http://localhost:8081/api/consultas/evento" | ConvertTo-Json
```

Respuesta esperada:

```json
{
  "servicio": "servicio-consulta",
  "mensaje": "Evento recibido del proveedor",
  "nombreEvento": "Festival Intercultural de Prueba",
  "estadoEvento": "PROGRAMADO",
  "datoPrueba": true
}
```

Esta segunda prueba permite comprobar que el servicio de consulta obtiene información del servicio de eventos y la utiliza para construir su respuesta.

## Solución de problemas

**`release version 21 not supported` al compilar.** Maven está usando un JDK anterior, por ejemplo Java 17 configurado en `JAVA_HOME`. En la terminal donde se va a iniciar el servicio, apuntar `JAVA_HOME` a un JDK 21 y comprobarlo:

```powershell
$env:JAVA_HOME = "C:\ruta\al\jdk-21"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
java -version
```

El cambio solo vale para esa terminal, así que hay que repetirlo en cada terminal nueva.

**`Port 8080 was already in use`.** Quedó abierto un servicio de una ejecución anterior. Cerrar esa terminal, o buscar el proceso y detenerlo:

```powershell
Get-NetTCPConnection -LocalPort 8080 | Select-Object OwningProcess
Stop-Process -Id <PID>
```

## Resultados de las pruebas de RNF

Se midieron tres requisitos no funcionales sobre el prototipo, en local, el 22/11/2026, con PowerShell 5.1, Java 21.0.13 y Spring Boot 4.1.3. El prototipo solo implementa INT-01, con una respuesta mínima y sin base de datos, así que estos tiempos no representan al sistema completo. El método de cada prueba y sus umbrales están en la sección 3 del informe, y las capturas en `evidencias/ejecucion/`.

| RNF | Resultado | Estado | Evidencia |
|---|---|---|---|
| RNF-01 Comportamiento temporal | 30 peticiones GET a `/api/consultas/evento`: promedio 0.0046 s y máximo 0.0148 s (umbral: máximo 1.0 s) | Cumple | `washington-04` |
| RNF-06 Modularidad | servicio-eventos responde solo en el puerto 8080, y servicio-consulta arranca en el 8081 con servicio-eventos apagado | Cumple | `washington-05`, `washington-06`, `washington-07` |
| RNF-02 Tolerancia a fallos | Con servicio-eventos apagado, las 5 peticiones a `/api/consultas/evento` reciben un 503 con mensaje claro, entre 0.018 y 0.039 s (umbral: 2 s). Antes de la corrección recibían un 500 | Cumple (antes de la corrección no se cumplía) | `washington-07` (antes), `washington-08` y `steffanny-04` (ahora) |

RNF-03, RNF-04 y RNF-05 dependen de la aplicación web y de servicio-usuarios, así que se medirán cuando existan.

## Estructura del repositorio

```text
.
├── README.md
├── BITACORA.md                     Bitácora del equipo
├── docs/
│   ├── main.tex, main.pdf          Informe de la entrega (fuente LaTeX y PDF)
│   ├── secciones/                  Secciones 01 a 05 del informe
│   ├── adr/                        ADR-001 y ADR-002
│   ├── diagramas/                  Diagramas C4 en .drawio y .pdf
│   └── referencias/                Bibliografía BibTeX (estilo IEEE)
├── evidencias/
│   ├── levantamiento/entrevistas/  Grabaciones de entrevistas y validaciones
│   └── ejecucion/                  Capturas de ejecución y de las pruebas de RNF
└── src/
    ├── servicio-eventos/           Proveedor REST (puerto 8080)
    └── servicio-consulta/          Consumidor REST (puerto 8081)
```

## Informe

El informe completo es [`docs/main.pdf`](docs/main.pdf). Sus secciones están en `docs/secciones/`:

1. `01-contexto.tex`: contexto y antecedentes del SREI.
2. `02-requisitos.tex`: historias de usuario y requisitos.
3. `03-arquitectura.tex`: diagramas C4, requisitos no funcionales, CAP/PACELC, riesgos y resultados de las mediciones.
4. `04-comunicacion.tex`: integraciones INT-01 a INT-09 y la implementación de INT-01.
5. `05-plan-aportes.tex`: roles, responsabilidades y aportes de cada integrante.

Para compilar el documento acumulativo se utiliza pdfLaTeX, archivo principal
`docs/main.tex`, y Biber para la bibliografía IEEE. Se requiere MiKTeX o TeX Live
con `babel` (español), `fontenc`, `lmodern`, `microtype`, `geometry`, `setspace`,
`graphicx`, `float`, `booktabs`, `longtable`, `array`, `tabularx`, `enumitem`,
`csquotes`, `etoolbox`, `xurl`, `hyperref`, `listings`, `biblatex`, `biblatex-ieee`
y `biber`. Desde la carpeta `docs/`:

```powershell
pdflatex -interaction=nonstopmode -halt-on-error main.tex
biber main
pdflatex -interaction=nonstopmode -halt-on-error main.tex
pdflatex -interaction=nonstopmode -halt-on-error main.tex
```

La Parte I conserva el análisis de E1, reorganizado según su guía. La Parte II
incorpora los archivos de E2 por apartado. Las secciones de otros responsables
se incluyen cuando están disponibles; el apartado de contrato está en
`docs/secciones/e2-04-contrato-api.tex`. No se reutilizan las capturas del taller
OpenAPI como evidencia de ejecución integrada de E2.

## Evidencias

- `evidencias/levantamiento/entrevistas/`: tres entrevistas grabadas (coordinadora de la carrera de Software, decano de la FCCDD y una docente de la Facultad de Ciencias de la Educación) y dos sesiones de validación de requisitos, con la coordinadora y con el decano. El README de esa carpeta lista cada archivo.
- `evidencias/ejecucion/`: capturas `01` a `03` con la respuesta del proveedor, la del consumidor y los servicios iniciados; capturas `washington-01` a `washington-07` con el arranque de los servicios, la prueba de INT-01 y las mediciones de RNF-01, RNF-02 y RNF-06.

## Alcance actual

Esta implementación corresponde al esqueleto funcional de la primera entrega. No es la versión completa del sistema: todavía no hay bases de datos, servicio-usuarios ni conexión con la aplicación web.

Los registros utilizados son de prueba y no provienen de usuarios reales.

## Forma de trabajo con Git

Cada integrante trabaja en sus propias ramas (`washington/...`, `jordan/...`, `steffanny/...`). Los cambios llegan a `main` por pull request con *merge commit*, para que el historial conserve quién hizo cada commit.

## Trabajos individuales

La carpeta [individual/washington-apunte/](individual/washington-apunte/) contiene el trabajo individual de Washington German Apunte Pazmiño correspondiente al taller GA-TL-03 de diseño y documentación del API REST con OpenAPI 3.

## Uso de inteligencia artificial

El uso de herramientas de IA en cada parte del trabajo se declara en el informe (`docs/main.pdf`). 
## Video

https://www.youtube.com/watch?v=qMHa4GX2Aow 
