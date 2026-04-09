# Salon Service

> Dịch vụ quản lý thông tin salon trong hệ thống SalonHub.

## Overview

Service này phụ trách:

- Lưu trữ dữ liệu salon trong PostgreSQL
- Cung cấp danh sách salon, chi tiết salon và tìm kiếm theo thành phố
- Cung cấp salon của chủ salon hiện tại dựa trên Bearer token
- Tích hợp với `user-service` qua OpenFeign để xác định owner

## Tech Stack

| Thành phần | Lựa chọn |
|-----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.5.3 |
| Cơ sở dữ liệu | PostgreSQL |
| Discovery | Eureka Client |
| Giao tiếp service | OpenFeign |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Chức năng |
|--------|----------|-----------|
| GET | `/api/salons` | Lấy danh sách toàn bộ salon |
| GET | `/api/salons/{salonId}` | Lấy chi tiết salon theo id |
| GET | `/api/salons/search?city={keyword}` | Tìm salon theo city |
| GET | `/api/salons/owner` | Lấy salon của chủ salon hiện tại từ Bearer token |

> Full API specification: [`docs/api-specs/salon-service.yaml`](../../docs/api-specs/notification-service.yaml)

## Running Locally

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy local
- Eureka Server sẵn sàng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_SERVER`
- `user-service` đang hoạt động nếu bạn cần gọi endpoint `/api/salons/owner`

### Chạy bằng Maven

```bash
cd services/salon-service

# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

Mặc định service chạy ở cổng `5002`.

### Chạy bằng Docker

```bash
cd services/salon-service

./mvnw clean package -DskipTests
docker build -t salon-service .
docker run -e DB_HOST=host.docker.internal -e EUREKA_SERVER=host.docker.internal -p 5002:5002 salon-service
```

## Project Structure

```text
salon-service/
|-- Dockerfile
|-- pom.xml
|-- readme.md
`-- src/
    |-- main/
    |   |-- java/com/example/
    |   |   |-- controller/
    |   |   |-- exception/
    |   |   |-- mapper/
    |   |   |-- model/
    |   |   |-- payload/dto/
    |   |   |-- repository/
    |   |   `-- service/
    |   `-- resources/
    |       |-- application.yaml
    |       `-- import.sql
    `-- test/
        `-- java/com/example/
```

## Environment Variables

| Biến | Mô tả | Mặc định |
|------|------|----------|
| `DB_HOST` | Host của PostgreSQL | `localhost` |
| `DB_USERNAME` | Tài khoản PostgreSQL | `postgres` |
| `DB_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_SERVER` | Host của Eureka server | `localhost` |


