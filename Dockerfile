# 1. Compilar e executar os testes com Java 21
FROM maven:3.9-amazoncorretto-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY exemplos/*.json exemplos/
COPY src/ src/
RUN mvn -B -ntp verify

# 2. Executar somente o JAR como usuário sem privilégios
FROM amazoncorretto:21
WORKDIR /app
COPY --from=build --chown=10001:10001 /app/target/*.jar app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
