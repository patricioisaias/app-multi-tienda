# =============================================================================
# MS-3 Movimientos y Alertas - Imagen para Render (Docker Web Service)
# =============================================================================
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /workspace

COPY gradle ./gradle
COPY gradlew settings.gradle.kts build.gradle.kts ./
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon

COPY src ./src
RUN ./gradlew bootJar --no-daemon -x test \
    && find build/libs -maxdepth 1 -name '*.jar' ! -name '*-plain.jar' -exec cp {} app.jar \;

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
COPY --from=build /workspace/app.jar /app/app.jar
USER spring:spring

ENV SPRING_PROFILES_ACTIVE=render
EXPOSE 8083

# Render inyecta la variable PORT; el perfil "render" usa H2 en memoria.
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT:-8083} -jar /app/app.jar"]
