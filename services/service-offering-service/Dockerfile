# GIAI ĐOẠN 1: BUILD (Xưởng đóng gói)
FROM maven:3.9.6-eclipse-temurin-21 AS builder
WORKDIR /app

# Copy cấu hình Maven trước để tối ưu hóa việc tải thư viện
COPY pom.xml .
RUN mvn dependency:go-offline

# Copy mã nguồn và đóng gói thành file JAR
COPY src ./src
RUN mvn clean package -DskipTests

# GIAI ĐOẠN 2: RUN (Thùng chứa vận hành)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Lấy file JAR từ xưởng builder ở trên bỏ vào thùng chứa này
COPY --from=builder /app/target/*.jar app.jar

# THAY ĐỔI CỔNG NÀY CHO TỪNG SERVICE TƯƠNG ỨNG:
# User-service: 5001 | Salon-service: 5002 | Service-offering: 5004 | Payment: 5006
EXPOSE 5004

ENTRYPOINT ["java", "-jar", "app.jar"]