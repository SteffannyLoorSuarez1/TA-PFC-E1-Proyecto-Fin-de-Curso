# Etapa de compilacion
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .

RUN mvn -B dependency:go-offline

COPY src ./src

RUN mvn -B clean package -DskipTests

# Etapa de ejecucion
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -S srei && adduser -S srei -G srei

COPY --from=build --chown=srei:srei /app/target/*.jar app.jar

USER srei

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
