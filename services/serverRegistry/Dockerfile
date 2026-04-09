# Giai đoạn 1: Build (Dùng JDK 17 và Maven)
FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /app

# 1. Copy file cấu hình Maven
COPY pom.xml .
RUN mvn dependency:go-offline

# 2. Copy mã nguồn của Eureka Server
COPY src ./src

# 3. Build code ra file JAR
RUN mvn clean package -DskipTests

# Giai đoạn 2: Chạy ứng dụng (Dùng JRE 17 cho nhẹ)
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Copy file JAR từ giai đoạn builder sang
COPY --from=builder /app/target/*.jar app.jar

# Cổng mặc định của Eureka Server
EXPOSE 8761

# Lệnh khởi chạy
ENTRYPOINT [ "java", "-jar", "app.jar" ]