# Service Offering Service

> Dịch vụ quản lý các dịch vụ cụ thể mà salon đang cung cấp.

## Overview

Service này phụ trách:

- Lưu trữ dữ liệu service offering trong PostgreSQL
- Cung cấp danh sách dịch vụ theo salon
- Hỗ trợ lọc theo `categoryId`
- Cung cấp endpoint lấy nhiều service offering theo danh sách id cho các service khác như booking/payment

## Công nghệ sử dụng

| Component | Choice |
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

> Full API specification: [`docs/api-specs/service-offering-service.yaml`](../../docs/api-specs/service-offering-service.yaml)


## Running Locally

```bash
# From project root
# Chạy từ thư mục gốc của dự án
docker compose up service-offering-service --build
# Or run standalone (adapt to your stack)
cd service-offering-service/
mvn spring-boot:run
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

| Variable | Description | Default |
|------|------|----------|
| `SPRING_DATASOURCE_URL` | JDBC URL của PostgreSQL | `jdbc:postgresql://localhost:5432/ServiceOfferingServiceDB` |
| `SPRING_DATASOURCE_USERNAME` | Tài khoản PostgreSQL | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE` | URL của Eureka server | `http://localhost:8761/eureka/` |


