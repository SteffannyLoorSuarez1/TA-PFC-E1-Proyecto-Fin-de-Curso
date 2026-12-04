FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S srei && adduser -S srei -G srei
COPY --from=build /app/target/*.jar app.jar
USER srei
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
