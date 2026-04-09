# Giai đoạn 1: Build (Sử dụng Maven và JDK 21)
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

# 1. Copy file cấu hình Maven để tải thư viện trước
COPY pom.xml .
RUN mvn dependency:go-offline

# 2. Copy toàn bộ mã nguồn của Notification Service
COPY src ./src

# 3. Build code ra file JAR (bỏ qua Unit Test)
RUN mvn clean package -DskipTests

# Giai đoạn 2: Chạy ứng dụng (Sử dụng JRE 21 Alpine cực nhẹ)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy file JAR từ giai đoạn 'builder' sang
# Dùng *.jar để đảm bảo luôn lấy đúng file bất kể version
COPY --from=builder /app/target/*.jar app.jar

# Mở cổng 5007 cho Notification Service
EXPOSE 5007

# Lệnh khởi chạy
ENTRYPOINT ["java", "-jar", "app.jar"]