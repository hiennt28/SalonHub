# User Service

> Dịch vụ quản lý xác thực và hồ sơ người dùng cho hệ thống SalonHub.

## Tổng quan

Service này phụ trách:

- Đăng ký và đăng nhập người dùng thông qua Keycloak
- Làm mới access token
- Hoàn tất hồ sơ sau social login
- Cung cấp profile của người dùng hiện tại cho frontend và các service khác

## Công nghệ sử dụng

| Thành phần | Lựa chọn |
|-----------|----------|
| Ngôn ngữ | Java 21 |
| Framework | Spring Boot 3.5.3 |
| Cơ sở dữ liệu | PostgreSQL |
| Xác thực | Keycloak |
| Discovery | Eureka Client |
| Build Tool | Maven |

## Các API đang hoạt động

| Method | Endpoint | Chức năng |
|--------|----------|-----------|
| POST | `/auth/signup` | Đăng ký người dùng mới và trả về token |
| POST | `/auth/login` | Đăng nhập bằng email/password |
| GET | `/auth/access-token/refresh-token/{refreshToken}` | Đổi refresh token để lấy access token mới |
| POST | `/auth/social/complete` | Hoàn tất hồ sơ sau social login và gán role |
| GET | `/api/users/profile` | Lấy hồ sơ hiện tại từ Bearer token |

## Chạy cục bộ

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy local
- Keycloak sẵn sàng tại local hoặc truy cập được từ service
- Eureka Server sẵn sàng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_SERVER`

### Chạy bằng Maven

```bash
cd services/user-service

# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

Mặc định service chạy ở cổng `5001`.

### Chạy bằng Docker

```bash
cd services/user-service

./mvnw clean package -DskipTests
docker build -t user-service .
docker run --env-file .env -p 5001:5001 user-service
```

## Cấu trúc thư mục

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

## Biến môi trường

| Biến | Mô tả | Mặc định |
|------|------|----------|
| `EUREKA_SERVER` | Host của Eureka server | `localhost` |
| `KEYCLOAK_BASE_URL` | Base URL của Keycloak | `http://localhost:8080` |
| `KEYCLOAK_REALM` | Realm của Keycloak | `master` |
| `KEYCLOAK_CLIENT_ID` | Client id dùng để lấy token | `salon-booking-client` |
| `KEYCLOAK_CLIENT_SECRET` | Client secret của Keycloak | để trống |
| `KEYCLOAK_USERNAME` | Tài khoản admin Keycloak | `admin` |
| `KEYCLOAK_PASSWORD` | Mật khẩu admin Keycloak | `admin` |
| `KEYCLOAK_CLIENT_DB_ID` | Internal client id của Keycloak | để trống |

## Kiểm thử

```bash
cd services/user-service

# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```
