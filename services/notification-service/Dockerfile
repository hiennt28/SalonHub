FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/notification-service-0.0.1-SNAPSHOT.jar  notification.jar

EXPOSE 5007

ENTRYPOINT [ "java", "-jar", "notification.jar" ]


