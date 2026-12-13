FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup \
   && mkdir -p /app/database /app/reports \
   && chown -R appuser:appgroup /app
COPY --from=builder --chown=appuser:appgroup /build/target/app.jar app.jar
USER appuser
ENTRYPOINT ["java", "-jar", "app.jar"]