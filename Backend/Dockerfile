# Stage 1: Build executable Spring Boot JAR
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app

COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN chmod +x gradlew && ./gradlew dependencies --no-daemon

COPY src ./src
RUN ./gradlew bootJar -x test --no-daemon

# Stage 2: Minimal non-root JRE runtime tuned for 512MB containers
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/build/libs/*.jar /app/app.jar
RUN chown app:app /app/app.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-Xms64m", "-Xmx280m", "-Djava.security.egd=file:/dev/./urandom", "-jar", "/app/app.jar"]
