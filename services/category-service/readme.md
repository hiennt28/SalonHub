# Category Service

> Dịch vụ quản lý danh mục dịch vụ theo từng salon trong hệ thống SalonHub.

## Overview

Dịch vụ này chịu trách nhiệm lưu trữ và cung cấp dữ liệu category gắn với salon.

- Sở hữu dữ liệu category trong PostgreSQL.
- Cho phép chủ salon tạo category mới cho salon của mình thông qua access token.
- Cho phép chủ salon xóa category thuộc salon của mình.
- Cung cấp API đọc danh sách category theo salon và lấy chi tiết category.
- Tích hợp với `salon-service` qua OpenFeign để xác định salon hiện tại của chủ salon.

## Tech Stack

| Component | Choice |
|-----------|--------|
| Language | Java 21 |
| Framework | Spring Boot 3.5.13 |
| Database | PostgreSQL |
| Discovery | Eureka Client |
| Client Communication | OpenFeign |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/categories/salon/{salonId}` | Lấy toàn bộ category của một salon |
| GET | `/api/categories/{categoryId}` | Lấy chi tiết category theo id |
| POST | `/api/categories/salon-owner` | Tạo category mới cho salon của chủ salon hiện tại |
| DELETE | `/api/categories/salon-owner/{categoryId}` | Xóa category nếu thuộc salon của chủ salon hiện tại |
| GET | `/api/categories/salon-owner/salon/{salonId}/category/{categoryId}` | Lấy category theo `categoryId` và `salonId` |



## Running Locally

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy trên máy local
- Eureka Server khả dụng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE`
- `salon-service` phải hoạt động và được đăng ký với Eureka để nhóm API `salon-owner` có thể xác định salon của người dùng hiện tại

### Chạy bằng Maven

```bash
cd services/category-service

# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

Mặc định service chạy ở cổng `5003`.

### Chạy bằng Docker

```bash
cd services/category-service

# Build file jar trước
./mvnw clean package -DskipTests

# Build và chạy container
docker build -t category-service .
docker run -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/CategoryServiceDB -e EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE=http://host.docker.internal:8761/eureka/ -p 5003:5003 category-service
```

## Project Structure

```text
category-service/
|-- Dockerfile
|-- pom.xml
|-- readme.md
`-- src/
    |-- main/
    |   |-- java/com/example/
    |   |   |-- controller/    # API category cho client và salon owner
    |   |   |-- exception/     # Exception nghiệp vụ
    |   |   |-- model/         # Entity JPA
    |   |   |-- payload/dto/   # DTO trao đổi với service khác
    |   |   |-- repository/    # Tầng truy cập dữ liệu
    |   |   `-- service/       # Xử lý nghiệp vụ và gọi salon-service
    |   `-- resources/
    |       |-- application.yaml
    |       `-- import.sql
    `-- test/
        `-- java/com/example/
```

## Environment Variables

Service sử dụng placeholder trong Spring configuration để đọc biến môi trường khi khởi động.

| Variable | Description | Default |
|----------|-------------|---------|
| `SPRING_DATASOURCE_URL` | JDBC URL của PostgreSQL | `jdbc:postgresql://localhost:5432/CategoryServiceDB` |
| `SPRING_DATASOURCE_USERNAME` | Tài khoản đăng nhập PostgreSQL | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE` | URL của Eureka server | `http://localhost:8761/eureka/` |



## Testing

Chạy test của service bằng Maven:

```bash
cd services/category-service

# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```


