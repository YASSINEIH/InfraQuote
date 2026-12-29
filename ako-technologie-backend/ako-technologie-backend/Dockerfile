# ---------- Stage 1: build ----------
FROM maven:3.10.2-eclipse-temurin-27 AS build
WORKDIR /workspace

# Cache dependencies
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Build
COPY src ./src
RUN mvn -B -q clean package -Dmaven.test.skip=true

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:21-jre-alpine AS runtime

# Non-root user with a fixed numeric id
RUN addgroup -S -g 10001 app && adduser -S -u 10001 -G app app

WORKDIR /app
COPY --from=build /workspace/target/app.jar ./app.jar
USER 10001:10001

ENV JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseG1GC"
EXPOSE 3000

HEALTHCHECK --interval=10s --timeout=3s --start-period=90s --retries=5 \
  CMD wget -qO /dev/null http://127.0.0.1:3000/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
