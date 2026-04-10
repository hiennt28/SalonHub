# Category Service

> Dịch vụ quản lý category của từng salon trong hệ thống SalonHub.

## Overview

Service này phụ trách:

- Lưu trữ dữ liệu category trong PostgreSQL
- Cung cấp danh sách category theo salon
- Cung cấp chi tiết category theo id
- Cung cấp endpoint nội bộ để kiểm tra category có thuộc một salon cụ thể hay không

## Tech Stack

| Component | Choice |
|-----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.5.13 |
| Cơ sở dữ liệu | PostgreSQL |
| Discovery | Eureka Client |
| Giao tiếp service | OpenFeign |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Chức năng |
|--------|----------|-----------|
| GET | `/api/categories/salon/{salonId}` | Lấy toàn bộ category của một salon |
| GET | `/api/categories/{categoryId}` | Lấy chi tiết category theo id |
| GET | `/api/categories/salon-owner/salon/{salonId}/category/{categoryId}` | Lấy category theo `salonId` và `categoryId` |

> Full API specification: [`docs/api-specs/category-service.yaml`](../../docs/api-specs/category-service.yaml)

## Running Locally

```bash
# From project root
# Chạy từ thư mục gốc của dự án
docker compose up category-service --build
# Or run standalone (adapt to your stack)
cd category-service/
mvn spring-boot:run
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
    |   |   |-- controller/
    |   |   |-- exception/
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
| `SERVER_PORT` | Cổng để chạy ứng dụng | `5003` |


