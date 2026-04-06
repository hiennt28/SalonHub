# Stage 1: Build stage (Sử dụng Maven Wrapper có sẵn trong thư mục của bạn)
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

# Copy các file cấu hình Maven và wrapper trước để tận dụng Docker cache
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw
# Tải các dependencies về trước (giúp build nhanh hơn ở các lần sau)
RUN ./mvnw dependency:go-offline

# Copy toàn bộ mã nguồn và build file jar
COPY src ./src
RUN ./mvnw clean package -DskipTests

# Stage 2: Run stage (Chỉ giữ lại JRE và file jar để tối ưu dung lượng)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Tạo một user không có quyền root để tăng tính bảo mật
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

# Copy file jar từ stage build sang (tên file jar thường theo cấu dạng artifactId-version.jar)
# Bạn có thể kiểm tra tên chính xác trong pom.xml hoặc dùng ký tự đại diện *
COPY --from=build /app/target/*.jar app.jar

# Frontend chạy trên port 3000 như bạn đã thiết lập
EXPOSE 3000

# Chạy ứng dụng
ENTRYPOINT ["java", "-jar", "app.jar"]