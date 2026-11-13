FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY target/ledger-service-1.0.0.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-XX:+UseG1GC", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
