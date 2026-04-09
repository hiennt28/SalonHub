# User Service

> Dịch vụ quản lý xác thực và hồ sơ người dùng cho hệ thống SalonHub.

## Overview

Service này phụ trách:

- Đăng ký và đăng nhập người dùng thông qua Keycloak
- Làm mới access token
- Hoàn tất hồ sơ sau social login
- Cung cấp profile của người dùng hiện tại cho frontend và các service khác

## Tech Stack

| Component | Choice |
|-----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.5.3 |
| Cơ sở dữ liệu | PostgreSQL |
| Xác thực | Keycloak |
| Discovery | Eureka Client |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-----------|
| POST | `/auth/signup` | Đăng ký người dùng mới và trả về token |
| POST | `/auth/login` | Đăng nhập bằng email/password |
| GET | `/auth/access-token/refresh-token/{refreshToken}` | Đổi refresh token để lấy access token mới |
| POST | `/auth/social/complete` | Hoàn tất hồ sơ sau social login và gán role |
| GET | `/api/users/profile` | Lấy hồ sơ hiện tại từ Bearer token |

> Full API specification: [`docs/api-specs/user-service.yaml`](../../docs/api-specs/user-service.yaml)

## Running Locally

```bash
# From project root
# Chạy từ thư mục gốc của dự án
docker compose up user-service --build
# Or run standalone (adapt to your stack)
cd user-service/
mvn spring-boot:run
```

## Project Structure

```text
user-service/
|-- Dockerfile
|-- pom.xml
|-- readme.md
`-- src/
    |-- main/
    |   |-- java/com/example/
    |   |   |-- config/
    |   |   |-- controller/
    |   |   |-- model/
    |   |   |-- repository/
    |   |   `-- service/
    |   `-- resources/
    |       `-- application.yaml
    `-- test/
        `-- java/com/example/
```

## Environment Variables

| Variable | Description | Defaulth |
|------|------|----------|
| `EUREKA_SERVER` | Host của Eureka server | `localhost` |
| `KEYCLOAK_BASE_URL` | Base URL của Keycloak | `http://localhost:8080` |
| `KEYCLOAK_REALM` | Realm của Keycloak | `master` |
| `KEYCLOAK_CLIENT_ID` | Client id dùng để lấy token | `salon-booking-client` |
| `KEYCLOAK_CLIENT_SECRET` | Client secret của Keycloak | để trống |
| `KEYCLOAK_USERNAME` | Tài khoản admin Keycloak | `admin` |
| `KEYCLOAK_PASSWORD` | Mật khẩu admin Keycloak | `admin` |
| `KEYCLOAK_CLIENT_DB_ID` | Internal client id của Keycloak | để trống |


