FROM eclipse-temurin:17-jre-jammy 
WORKDIR /app

COPY target/gateway-0.0.1-SNAPSHOT.jar  api.jar

EXPOSE 5000

ENTRYPOINT [ "java", "-jar", "api.jar" ]


