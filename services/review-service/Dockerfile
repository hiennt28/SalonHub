FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY target/review-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 5008

ENTRYPOINT ["java", "-jar", "app.jar"]
