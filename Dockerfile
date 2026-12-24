# Stage 1: Build React frontend
FROM node:22-alpine AS frontend-build

WORKDIR /app/frontend

COPY frontend/package*.json ./
RUN npm ci

COPY frontend/ .
RUN npm run build


# Stage 2: Build Spring Boot backend
FROM maven:3.9-eclipse-temurin-21 AS backend-build

WORKDIR /app/backend

COPY backend/pom.xml .
RUN mvn dependency:go-offline -B

COPY backend/src ./src

# Include React build inside Spring Boot
COPY --from=frontend-build /app/frontend/dist/ \
    ./src/main/resources/static/

RUN mvn clean package -DskipTests


# Stage 3: Production runtime
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=backend-build \
    /app/backend/target/incident-helpdesk-1.0.0.jar \
    app.jar

EXPOSE 10000

ENTRYPOINT ["java", "-jar", "app.jar"]