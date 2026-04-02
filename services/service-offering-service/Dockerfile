FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY target/service-offering-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 5004

ENTRYPOINT ["java", "-jar", "app.jar"]
