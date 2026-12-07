# ADR-005: Estrategia de contenerización del SREI


## 1. Información general

- Proyecto: Sistema de Registro de Eventos Interculturales (SREI).
- Entrega: TA-PFC-E2.
- Responsable: Steffanny Loor Suárez.
- Estado: aceptado e implementado para la prueba de concepto de E2.
- Relación: ADR-003, descomposición en microservicios.


## 2. Contexto

Durante la primera entrega del SREI se estableció una arquitectura
distribuida con servicios independientes.

La ejecución individual de los servicios requiere configurar
dependencias, versiones de Java y parámetros de comunicación.

Para la segunda entrega se necesita un entorno reproducible que
permita construir y ejecutar los componentes de forma coordinada.

La infraestructura debe facilitar la integración del equipo sin
depender de configuraciones particulares de cada computadora.


## 3. Requisitos de la decisión

- Utilizar Java 21 en los microservicios.
- Mantener una base de datos independiente por servicio.
- Evitar almacenar credenciales reales en el repositorio.
- Automatizar la construcción de imágenes.
- Conservar los datos después de reiniciar los contenedores.
- Comprobar la disponibilidad de las dependencias.
- Facilitar la reproducción de la prueba de concepto.
- Mantener los servicios internos separados del acceso público.


## 4. Alternativas consideradas

### 4.1. Ejecución manual

Cada integrante instala Java, Maven y PostgreSQL
directamente en su computadora.

Ventajas:

- Permite ejecutar los servicios desde el entorno de desarrollo.
- Facilita la depuración individual.

Desventajas:

- Puede generar diferencias entre ambientes.
- Requiere configurar manualmente las dependencias.
- Dificulta reproducir la infraestructura completa.

### 4.2. Docker con contenedores independientes

Cada componente se construye como una imagen independiente
y se ejecuta mediante comandos individuales de Docker.

Ventajas:

- Aislamiento de dependencias.
- Portabilidad de las imágenes.

Desventajas:

- Configuración manual de redes y volúmenes.
- Mayor dificultad para coordinar el arranque.
- Mayor cantidad de comandos para reproducir el sistema.

### 4.3. Docker Compose

Se define la infraestructura mediante un archivo declarativo
que centraliza servicios, redes, volúmenes y dependencias.

Ventajas:

- Configuración versionada junto al código fuente.
- Arranque coordinado de los componentes.
- Administración centralizada de la infraestructura.
- Facilita la integración de los microservicios.

Desventajas:

- Requiere disponer de Docker y Docker Compose.
- Incrementa el consumo de recursos durante la ejecución.
- No proporciona alta disponibilidad entre varios servidores.


## 5. Decisión arquitectónica

Se selecciona Docker Compose para coordinar el entorno local
de desarrollo y la prueba de concepto del SREI.

Cada microservicio dispone de su propia imagen y configuración.

La construcción de las aplicaciones Java utilizará Dockerfiles
multi-stage para separar compilación y ejecución.


## 6. Construcción de imágenes

### 6.1. Etapa de compilación

Se utiliza una imagen con Maven y Eclipse Temurin JDK 21.

Esta etapa descarga las dependencias declaradas en pom.xml
y genera el archivo JAR de la aplicación.

La separación permite evitar que las herramientas de compilación
formen parte de la imagen final de ejecución.

### 6.2. Etapa de ejecución

Se utiliza Eclipse Temurin JRE 21 sobre Alpine Linux.

La imagen final incorpora el JAR generado en la etapa anterior.

Se configura un usuario sin privilegios administrativos para
reducir los riesgos asociados a ejecutar procesos como root.

Los archivos dockerignore excluyen artefactos locales y archivos
innecesarios del contexto de construcción.


## 7. Distribución de componentes

| Componente | Puerto interno | Estado |
|---|---:|---|
| Servicio de eventos | 8080 | Definido en Compose |
| Servicio de consulta | 8081 | Definido en Compose |
| Servicio de usuarios | 8082 | Integrado en Compose |
| API Gateway | 8000 | Integrado en Compose |
| PostgreSQL eventos | 5432 | Integrado en Compose |
| PostgreSQL consulta | 5432 | Integrado en Compose |
| PostgreSQL usuarios | 5432 | Integrado en Compose |


El Gateway es el punto de acceso público de la arquitectura y publica exclusivamente el puerto 8000.

Los microservicios y las bases de datos no necesitan publicar
sus puertos directamente en el equipo anfitrión.


## 8. Persistencia de datos

Se establece una instancia PostgreSQL independiente por servicio.

| Base de datos | Servicio propietario | Volumen |
|---|---|---|
| db-eventos | Eventos | datos-eventos |
| db-consulta | Consulta | datos-consulta |
| db-usuarios | Usuarios | datos-usuarios |

Cada servicio deberá acceder únicamente a su propia base.

Los volúmenes permiten conservar los datos cuando se recrean
los contenedores sin eliminar explícitamente dichos volúmenes.

La incorporación de Flyway permitirá versionar los cambios
estructurales de las bases de datos.


## 9. Redes de comunicación

La configuración definitiva utiliza cinco redes de tipo bridge:

- red-publica: acceso al API Gateway.
- red-servicios: comunicación entre Gateway y microservicios.
- red-eventos: acceso privado a la base de eventos.
- red-consulta: acceso privado a la base de consulta.
- red-usuarios: acceso privado a la base de usuarios.

Las cuatro redes internas utilizan `internal: true`.
El Gateway pertenece a red-publica y red-servicios.
Cada microservicio pertenece a red-servicios y a la red
privada de su propia base de datos.

RabbitMQ no se despliega en el Compose definitivo de E2.
La mensajería asíncrona permanece documentada en ADR-004.

## 10. Gestión de credenciales

Las variables de entorno permiten separar la configuración
de infraestructura del código fuente de las aplicaciones.

El archivo .env.example identifica las variables necesarias
sin almacenar contraseñas ni tokens reales.

El archivo .env se excluye del control de versiones mediante
las reglas incorporadas en gitignore.

Las variables de conexión utilizan los prefijos EVENTOS_DB_,
CONSULTA_DB_ y USUARIOS_DB_. El Gateway y el servicio de
usuarios comparten la variable JWT_SECRETO.

## 11. Disponibilidad y orden de arranque

Las tres instancias PostgreSQL utilizan pg_isready con un
intervalo de 10 segundos, timeout de 5 segundos, cinco
reintentos y periodo inicial de 15 segundos.

Los cuatro Dockerfiles incorporan comprobaciones HTTP
mediante Spring Boot Actuator.

| Aplicación | Intervalo | Timeout | Reintentos | Inicio |
|---|---:|---:|---:|---:|
| Gateway | 15 s | 3 s | 5 | 40 s |
| Eventos | 15 s | 3 s | 5 | 40 s |
| Usuarios | 15 s | 3 s | 5 | 40 s |
| Consulta | 30 s | 5 s | 3 | 40 s |

Cada microservicio depende de su propia base de datos
mediante la condición service_healthy.

Consulta también espera la disponibilidad de eventos.
El Gateway espera que los tres microservicios alcancen
un estado saludable antes de iniciar.

Estas dependencias coordinan el arranque inicial, pero
no sustituyen los mecanismos de resiliencia durante
la ejecución de las aplicaciones.

## 12. Consecuencias positivas

- Mayor reproducibilidad del entorno.
- Separación entre compilación y ejecución.
- Aislamiento de las bases de datos.
- Persistencia mediante volúmenes.
- Configuración centralizada de infraestructura.
- Menor dependencia de instalaciones locales de Java.
- Facilidades para integrar los aportes del equipo.


## 13. Riesgos y limitaciones

| Riesgo | Medida propuesta |
|---|---|
| Variables incompatibles | Unificar nombres con el equipo |
| Consumo elevado de memoria | Supervisar recursos de Docker |
| Dependencias no disponibles | Incorporar healthchecks |
| Pérdida de datos | Conservar los volúmenes |
| Exposición de credenciales | Excluir archivos de secretos |
| Diferencias entre servicios | Validar la configuración integrada |
| Fallos durante la compilación | Construir y probar cada imagen |

Docker Compose se utiliza para la prueba de concepto local.
No se considera una solución de alta disponibilidad productiva.


## 14. Criterios de verificación

| Comprobación | Resultado |
|---|---|
| Validación de sintaxis de Compose | Realizada durante la configuración inicial |
| Compilación del servicio de consulta | Exitosa |
| Pruebas automatizadas de INT-01 | 7 pruebas exitosas |
| Integración de usuarios y Gateway | Incorporada en main |
| Inicio de siete contenedores | Reportado en la integración grupal |
| Comunicación entre servicios | Verificada en la PoC grupal |
| Acceso autenticado | Documentado en la PoC grupal |
| RabbitMQ | Fuera del alcance ejecutable de E2 |

Las comprobaciones individuales del servicio de consulta
se realizaron mediante Maven. La validación integral de
Docker Compose corresponde a las pruebas grupales.

Las mediciones y capturas de ejecución se documentan en
la sección de prueba de concepto del informe.

### Comandos de reproducción

Completar primero el archivo .env local siguiendo el README.

    docker compose config --quiet
    docker compose up -d --build
    docker compose ps
    docker compose logs
    docker compose down

No utilizar docker compose down -v cuando se necesite
conservar los datos de PostgreSQL.

## 15. Evidencias y trazabilidad

Archivos relacionados con la decisión:

- docker-compose.yml
- .env.example
- .gitignore
- src/servicio-eventos/Dockerfile
- src/servicio-consulta/Dockerfile
- gateway/Dockerfile
- src/servicio-usuarios/Dockerfile
- src/servicio-eventos/.dockerignore
- src/servicio-consulta/.dockerignore

Commits relacionados:

- 246f40f: construcción multi-stage del servicio de consulta.
- 208bb3f: contenerización y variables de entorno.
- fc79bbd: infraestructura Docker Compose.
- 051c743: persistencia de inscripciones con PostgreSQL, Flyway y JPA.
- 60f99b4: comunicación INT-01 y pruebas automatizadas.
- PR #32: integración de los aportes iniciales de contenerización.
- PR #40: integración grupal de consulta y su base de datos.


## 16. Alcance final y trabajo futuro

La configuración definitiva de E2 comprende siete
contenedores, cinco redes y tres volúmenes persistentes.

El servicio de consulta incorpora PostgreSQL, Flyway,
JPA y la comunicación REST/HTTP con eventos.

La operación INT-01 utiliza el endpoint consumidor
GET /api/consultas/evento/{id}, conforme al contrato
OpenAPI 2.3.0 del proyecto.

Quedan fuera del alcance de la PoC el despliegue de
RabbitMQ, la alta disponibilidad entre servidores,
los respaldos automatizados y la gestión productiva
de secretos.

La decisión se considera implementada para el entorno
local de integración de E2.
