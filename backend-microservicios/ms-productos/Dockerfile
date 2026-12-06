# =============================================================================
# MS-2 Productos - Imagen para Render (Docker Web Service)
# =============================================================================
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -DskipTests dependency:go-offline

COPY src ./src
RUN ./mvnw -q -DskipTests package \
    && find target -maxdepth 1 -name '*.jar' ! -name '*.original' -exec cp {} app.jar \;

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /workspace/app.jar /app/app.jar
USER spring:spring

ENV SPRING_PROFILES_ACTIVE=render
EXPOSE 8082

# Render inyecta la variable PORT; el perfil "render" usa H2 en memoria.
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT:-8082} -jar /app/app.jar"]
