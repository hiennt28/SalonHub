# Giai đoạn 1: Build file JAR (Sử dụng Maven và JDK 17)
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /app

# Copy file cấu hình maven và mã nguồn vào container
COPY pom.xml .
COPY src ./src

# Chạy lệnh build (bỏ qua chạy thử test để nhanh hơn)
RUN mvn clean package -DskipTests

# Giai đoạn 2: Tạo Image chạy ứng dụng (Sử dụng JRE 17 cho nhẹ)
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Copy file JAR từ giai đoạn builder sang (Lưu ý tên file JAR phải khớp)
# Dùng *.jar để Docker tự tìm nếu bạn không chắc chắn version
COPY --from=builder /app/target/*.jar app.jar

EXPOSE 5000

ENTRYPOINT [ "java", "-jar", "app.jar" ]