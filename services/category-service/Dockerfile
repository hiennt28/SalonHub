# Đổi từ 17 sang 21 ở dòng này
FROM maven:3.9.6-eclipse-temurin-21 AS builder 
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline

COPY src ./src

RUN mvn clean package -DskipTests

# Đổi từ 17 sang 21 ở dòng này luôn cho đồng bộ
FROM eclipse-temurin:21-jre-alpine 
WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

EXPOSE 5003

ENTRYPOINT ["java", "-jar", "app.jar"]