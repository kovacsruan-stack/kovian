# Build the Spring Boot application inside the image so local and production
# containers do not depend on a pre-existing target/*.jar artifact.
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src src
RUN ./mvnw -B -Dmaven.test.skip=true clean package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
RUN chown -R 10001:10001 /app
USER 10001:10001
EXPOSE 10000
ENV SPRING_PROFILES_ACTIVE=prod
ENV SERVER_PORT=10000
ENTRYPOINT ["sh", "-c", "exec java -Dserver.port=${SERVER_PORT:-10000} -jar app.jar"]
