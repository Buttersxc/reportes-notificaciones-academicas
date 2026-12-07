# Imagen de cualquier microservicio:  docker build --build-arg MODULE=reportes-service -t reportes-service .
# MODULE: usuarios-service | estudiantes-service | reportes-service | notificaciones-service
#         ia-service | auditoria-service | api-gateway

FROM maven:3.9-eclipse-temurin-17 AS build
ARG MODULE
WORKDIR /src
COPY . .
RUN mvn -B -q -pl ${MODULE} -am -DskipTests package

FROM eclipse-temurin:17-jre
ARG MODULE
# curl: lo usa el healthcheck de docker-compose (GET /actuator/health)
RUN apt-get update     && apt-get install -y --no-install-recommends curl     && rm -rf /var/lib/apt/lists/*     && useradd --system --uid 1001 app
WORKDIR /app
COPY --from=build /src/${MODULE}/target/${MODULE}-1.0.0.jar app.jar
USER app
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
