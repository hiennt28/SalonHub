# Giai đoạn 1: Build (Sử dụng JDK 21 và Maven)
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

# 1. Copy file cấu hình Maven trước để cache dependencies (tối ưu tốc độ build)
COPY pom.xml .

# 2. Tải các thư viện cần thiết (điều này giúp lần build sau nhanh hơn)
RUN mvn dependency:go-offline

# 3. Copy toàn bộ mã nguồn (bao gồm cả các file tĩnh trong src/main/resources)
COPY src ./src

# 4. Build dự án ra file JAR
RUN mvn clean package -DskipTests

# Giai đoạn 2: Chạy ứng dụng (Sử dụng JRE 21 nhẹ)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy file JAR vừa build từ giai đoạn 'builder' sang
COPY --from=builder /app/target/*.jar app.jar

# Cổng 3000 như cấu hình trong application.yml của bạn
EXPOSE 3000

# Lệnh khởi chạy
ENTRYPOINT ["java", "-jar", "app.jar"]