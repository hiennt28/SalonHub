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
|---|---|---|
| `DB_HOST` | Host của database PostgreSQL | `localhost` |
| `DB_PORT` | Cổng của database PostgreSQL | `5432` |
| `DB_USERNAME` | Tài khoản đăng nhập PostgreSQL | `postgres` |
| `DB_PASSWORD` | Mật khẩu đăng nhập PostgreSQL | `123456` |
| `EUREKA_HOST` | Host của Eureka server | `localhost` |
| `EUREKA_PORT` | Cổng của Eureka server | `8761` |
| `SERVER_PORT` | Cổng để chạy ứng dụng  | `5004` |


