FROM eclipse-temurin:17-jdk-alpine

WORKDIR /app

COPY target/category-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 5003

ENTRYPOINT ["java", "-jar", "app.jar"]
