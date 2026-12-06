# ADR-005: Estrategia de contenerización del SREI

## 1. Información general

- Proyecto: Sistema de Registro de Eventos Interculturales (SREI).
- Entrega: TA-PFC-E2.
- Responsable: Steffanny Loor Suárez.
- Estado: propuesta parcialmente implementada.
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

Cada integrante instala Java, Maven, PostgreSQL y RabbitMQ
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

Cada microservicio contará con su propia imagen y configuración.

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
| Servicio de usuarios | 8082 | Integración pendiente |
| API Gateway | 8000 | Integración pendiente |
| PostgreSQL | 5432 | Definido en Compose |
| RabbitMQ | 5672 | Definido en Compose |

El Gateway será el punto de acceso público de la arquitectura.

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

La configuración inicial utiliza las siguientes redes:

- red-servicios: comunicación entre aplicaciones y RabbitMQ.
- red-eventos: acceso privado a la base de eventos.
- red-consulta: acceso privado a la base de consulta.
- red-usuarios: acceso privado a la base de usuarios.

Las redes privadas de bases de datos reducen la exposición
de los componentes de persistencia.

La separación definitiva de la red pública del Gateway se
completará durante la integración de los servicios restantes.

## 10. Gestión de credenciales

Las variables de entorno permiten separar la configuración
de infraestructura del código fuente de las aplicaciones.

El archivo .env.example identifica las variables necesarias
sin almacenar contraseñas ni tokens reales.

El archivo .env se excluye del control de versiones mediante
las reglas incorporadas en gitignore.

Los nombres de las variables deberán ajustarse a los acuerdos
del equipo antes de completar la integración.

## 11. Disponibilidad y orden de arranque

PostgreSQL incorpora comprobaciones mediante pg_isready.

RabbitMQ utiliza rabbitmq-diagnostics para comprobar
la disponibilidad del broker.

Docker Compose establece dependencias mediante depends_on.

La condición service_healthy permite esperar la disponibilidad
de las dependencias que cuentan con healthcheck.

Los microservicios deberán incorporar comprobaciones propias
mediante Spring Boot Actuator.

Un contenedor iniciado no garantiza que su aplicación esté
preparada para recibir solicitudes.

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

| Comprobación | Estado |
|---|---|
| Validación de sintaxis de Docker Compose | Realizada |
| Construcción de las imágenes | Pendiente de verificar |
| Inicio de las bases PostgreSQL | Pendiente de verificar |
| Disponibilidad de RabbitMQ | Pendiente de verificar |
| Integración del servicio de usuarios | Pendiente |
| Integración del Gateway | Pendiente |
| Comunicación entre microservicios | Pendiente de verificar |
| Acceso autenticado mediante Gateway | Pendiente |
| Reproducción desde un clon limpio | Pendiente |

### Comandos de verificación

    docker compose --env-file .env.example config --quiet
    docker compose build
    docker compose up -d
    docker compose ps
    docker compose logs
    docker compose down

Antes de iniciar los contenedores se deberá completar un archivo
.env local con las credenciales correspondientes.

## 15. Evidencias y trazabilidad

Archivos relacionados con la decisión:

- docker-compose.yml
- .env.example
- .gitignore
- src/servicio-eventos/Dockerfile
- src/servicio-consulta/Dockerfile
- src/servicio-eventos/.dockerignore
- src/servicio-consulta/.dockerignore

Commits relacionados:

- 246f40f: construcción multi-stage del servicio de consulta.
- 208bb3f: contenerización y variables de entorno.
- fc79bbd: infraestructura Docker Compose.

## 16. Trabajo pendiente

Completar la incorporación del servicio de usuarios y del Gateway.

Unificar las variables de entorno con los acuerdos técnicos.

Corregir el puerto del Gateway en el archivo de configuración.

Implementar las comprobaciones de salud de las aplicaciones.

Verificar la persistencia y comunicación entre los componentes.

Registrar evidencias reales de ejecución de la prueba de concepto.

Actualizar este ADR después de completar la integración.
