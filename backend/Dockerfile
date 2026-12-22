FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:21-jre-alpine
RUN adduser -D app
USER app
# Pa UTF-8, një OWNER_PASSWORD me "ë" do të lexohej gabim nga ambienti.
ENV LC_ALL=C.UTF-8
WORKDIR /app
COPY --from=build /app/target/loyalty-api.jar app.jar
ENV PORT=8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s CMD wget -qO /dev/null http://127.0.0.1:$PORT/actuator/health || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", "-jar", "app.jar"]
