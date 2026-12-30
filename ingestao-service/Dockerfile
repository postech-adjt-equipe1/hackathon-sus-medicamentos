# Build a partir da raiz do repositório: docker build -f ingestao-service/Dockerfile .
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY common-events/pom.xml common-events/
COPY ingestao-service/pom.xml ingestao-service/
COPY busca-service/pom.xml busca-service/
RUN mvn -q -B -pl ingestao-service -am dependency:go-offline || true
COPY common-events common-events
COPY ingestao-service ingestao-service
RUN mvn -q -B -pl ingestao-service -am package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/ingestao-service/target/ingestao-service-*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
