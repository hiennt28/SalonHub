# Service Offering Service

> Dịch vụ quản lý các dịch vụ cụ thể mà salon đang cung cấp.

## Overview

Service này phụ trách:

- Lưu trữ dữ liệu service offering trong PostgreSQL
- Cung cấp danh sách dịch vụ theo salon
- Hỗ trợ lọc theo `categoryId`
- Cung cấp endpoint lấy nhiều service offering theo danh sách id cho các service khác như booking/payment

## Công nghệ sử dụng

| Thành phần | Lựa chọn |
|-----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.5.13 |
| Cơ sở dữ liệu | PostgreSQL |
| Discovery | Eureka Client |
| Giao tiếp service | OpenFeign |
| Build Tool | Maven |

## Các API đang hoạt động

| Method | Endpoint | Chức năng |
|--------|----------|-----------|
| GET | `/api/service-offering/salon/{salonId}` | Lấy toàn bộ service offering của một salon, có thể lọc thêm theo `categoryId` |
| GET | `/api/service-offering/list/{ids}` | Lấy nhiều service offering theo danh sách id |

> Full API specification: [`docs/api-specs/notification-service.yaml`](../../docs/api-specs/service-offering-service.yaml)


## Running Locally

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy local
- Eureka Server sẵn sàng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE`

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

./mvnw clean package -DskipTests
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
    |   |   |-- controller/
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
| `SPRING_DATASOURCE_URL` | JDBC URL của PostgreSQL | `jdbc:postgresql://localhost:5432/ServiceOfferingServiceDB` |
| `SPRING_DATASOURCE_USERNAME` | Tài khoản PostgreSQL | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE` | URL của Eureka server | `http://localhost:8761/eureka/` |


