# Salon Service

> Dịch vụ quản lý thông tin salon trong hệ thống SalonHub.

## Overview

Service này phụ trách:

- Lưu trữ dữ liệu salon trong PostgreSQL
- Cung cấp danh sách salon, chi tiết salon và tìm kiếm theo thành phố
- Cung cấp salon của chủ salon hiện tại dựa trên Bearer token
- Tích hợp với `user-service` qua OpenFeign để xác định owner

## Tech Stack

| Component | Choice |
|-----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.5.3 |
| Cơ sở dữ liệu | PostgreSQL |
| Discovery | Eureka Client |
| Giao tiếp service | OpenFeign |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-----------|
| GET | `/api/salons` | Lấy danh sách toàn bộ salon |
| GET | `/api/salons/{salonId}` | Lấy chi tiết salon theo id |
| GET | `/api/salons/search?city={keyword}` | Tìm salon theo city |
| GET | `/api/salons/owner` | Lấy salon của chủ salon hiện tại từ Bearer token |

> Full API specification: [`docs/api-specs/salon-service.yaml`](../../docs/api-specs/salon-service.yaml)

## Running Locally

```bash
# From project root
# Chạy từ thư mục gốc của dự án
docker compose up salon-service --build
# Or run standalone (adapt to your stack)
cd salon-service/
mvn spring-boot:run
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

| Variable | Description | Default |
|------|------|----------|
| `DB_HOST` | Host của PostgreSQL | `localhost` |
| `DB_USERNAME` | Tài khoản PostgreSQL | `postgres` |
| `DB_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_SERVER` | Host của Eureka server | `localhost` |


