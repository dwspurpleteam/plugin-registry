FROM node:22-alpine AS frontend

WORKDIR /frontend

COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jre

RUN apt-get update && apt-get install -y --no-install-recommends wget && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY build/libs/simple-plugin-registry-0.0.1-SNAPSHOT.jar application.jar
COPY --from=frontend /frontend/dist /app/static

ENV SPRING_WEB_RESOURCES_STATIC_LOCATIONS=file:/app/static/

USER 1000:1000

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/application.jar"]
