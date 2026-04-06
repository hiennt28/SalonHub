# Service Offering Service

> Dịch vụ quản lý các dịch vụ cụ thể mà từng salon đang cung cấp trong hệ thống SalonHub.

## Overview

Dịch vụ này chịu trách nhiệm lưu trữ và cung cấp dữ liệu service offering theo salon và category.

- Sở hữu dữ liệu `service_offering` trong PostgreSQL.
- Cho phép chủ salon tạo service offering mới cho salon của mình.
- Cho phép chủ salon cập nhật service offering thuộc salon của mình.
- Cung cấp API đọc danh sách dịch vụ theo salon, lọc theo category, lấy theo id và lấy theo danh sách id.
- Tích hợp với `salon-service` để xác định salon hiện tại của chủ salon và với `category-service` để kiểm tra category có thuộc salon đó hay không.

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
| GET | `/api/service-offering/salon/{salonId}` | Lấy toàn bộ service offering của một salon, có thể lọc thêm theo `categoryId` |
| GET | `/api/service-offering/{id}` | Lấy chi tiết service offering theo id |
| GET | `/api/service-offering/list/{ids}` | Lấy nhiều service offering theo danh sách id |
| POST | `/api/service-offering/salon-owner` | Tạo service offering mới cho salon của chủ salon hiện tại |
| PUT | `/api/service-offering/salon-owner/{id}` | Cập nhật service offering nếu thuộc salon của chủ salon hiện tại |





## Running Locally

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy trên máy local
- Eureka Server khả dụng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE`
- `salon-service` và `category-service` phải hoạt động và được đăng ký với Eureka để nhóm API `salon-owner` có thể xác định salon hiện tại và kiểm tra category hợp lệ

### Chạy bằng Maven

```bash
cd services/service-offering-service

# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

Mặc định service chạy ở cổng `5004`.

### Chạy bằng Docker

```bash
cd services/service-offering-service

# Build file jar trước
./mvnw clean package -DskipTests

# Build và chạy container
docker build -t service-offering-service .
docker run -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/ServiceOfferingServiceDB -e EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE=http://host.docker.internal:8761/eureka/ -p 5004:5004 service-offering-service
```

## Project Structure

```text
service-offering-service/
|-- Dockerfile
|-- pom.xml
|-- readme.md
`-- src/
    |-- main/
    |   |-- java/com/example/
    |   |   |-- controller/    # API public và API cho salon owner
    |   |   |-- model/         # Entity JPA
    |   |   |-- payload/dto/   # DTO trao đổi với service khác
    |   |   |-- repository/    # Tầng truy cập dữ liệu
    |   |   `-- service/       # Xử lý nghiệp vụ và gọi salon/category service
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
| `SPRING_DATASOURCE_URL` | JDBC URL của PostgreSQL | `jdbc:postgresql://localhost:5432/ServiceOfferingServiceDB` |
| `SPRING_DATASOURCE_USERNAME` | Tài khoản đăng nhập PostgreSQL | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE` | URL của Eureka server | `http://localhost:8761/eureka/` |



## Testing

Chạy test của service bằng Maven:

```bash
cd services/service-offering-service

# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```



