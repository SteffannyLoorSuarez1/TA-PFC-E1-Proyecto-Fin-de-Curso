# Base: plantilla de Steffanny (E2). En PE-U2 yo (Washington Apunte) fijé las versiones de las dos imágenes para que el build sea reproducible en cualquier PC.
FROM maven:3.9.16-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21.0.13.1_2-jre-alpine
WORKDIR /app
RUN addgroup -S srei && adduser -S srei -G srei
COPY --from=build --chown=srei:srei /app/target/*.jar app.jar
USER srei
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=5 \
    CMD wget -q -O /dev/null http://localhost:8080/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
