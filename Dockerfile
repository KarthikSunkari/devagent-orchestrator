FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY . .
RUN mvn --batch-mode -DskipTests package

FROM eclipse-temurin:17-jre
RUN useradd --system --uid 10001 devagent
USER devagent
COPY --from=build /workspace/target/devagent-orchestrator-*.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
