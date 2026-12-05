# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# O cache do repositório Maven sobrevive entre builds, mesmo se um download falhar
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests -Dmaven.wagon.http.retryHandler.count=5 -Daether.connector.http.retryHandler.count=5

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system app
COPY --from=build /app/target/agendafacil-api.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
