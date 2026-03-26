FROM eclipse-temurin:17-jre-jammy 
WORKDIR /app

COPY target/serverRegistry-0.0.1-SNAPSHOT.jar  app.jar

EXPOSE 8761

ENTRYPOINT [ "java", "-jar", "app.jar" ]


