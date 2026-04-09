# Giai đoạn 1: Build (Sử dụng Maven 3.9 và JDK 21)
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

# 1. Copy file pom.xml để tải các thư viện (dependencies) trước
COPY pom.xml .
RUN mvn dependency:go-offline

# 2. Copy mã nguồn của service vào
COPY src ./src

# 3. Thực hiện build code ra file .jar (bỏ qua chạy Unit Test để build nhanh hơn)
RUN mvn clean package -DskipTests

# Giai đoạn 2: Chạy ứng dụng (Sử dụng JRE 21 alpine cho nhẹ)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Copy file .jar đã build thành công từ giai đoạn 'builder' ở trên
# Tên file JAR trong target sẽ được đổi thành app.jar cho dễ quản lý
COPY --from=builder /app/target/*.jar app.jar

# Mở cổng 5005 (Cổng mặc định của Booking Service trong docker-compose)
EXPOSE 5005

# Lệnh chạy ứng dụng Java
ENTRYPOINT ["java", "-jar", "app.jar"]