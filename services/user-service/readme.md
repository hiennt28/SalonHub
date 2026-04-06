# User Service

> Dịch vụ quản lý danh tính, xác thực và hồ sơ người dùng cho hệ thống SalonHub.

## Overview

Dịch vụ này chịu trách nhiệm đăng ký người dùng và quản lý dữ liệu hồ sơ.

- Sở hữu bảng `users` cục bộ trong PostgreSQL.
- Tích hợp với Keycloak để xử lý đăng ký, đăng nhập, làm mới token và gán vai trò.
- Lưu trữ và cung cấp thông tin hồ sơ người dùng như `fullName`, `email`, `phone` và `role`.
- Cung cấp cả endpoint xác thực lẫn endpoint CRUD/hồ sơ cho frontend và các service khác.

## Tech Stack

| Component  | Choice |
|------------|--------|
| Language   | Java 21 |
| Framework  | Spring Boot 3.5.3 |
| Database   | PostgreSQL |
| Auth       | Keycloak |
| Discovery  | Eureka Client |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/auth/signup` | Đăng ký người dùng mới trên Keycloak và lưu hồ sơ ở database cục bộ |
| POST | `/auth/login` | Xác thực bằng email/password và trả về access token cùng refresh token |
| GET | `/auth/access-token/refresh-token/{refreshToken}` | Đổi refresh token lấy access token mới |
| POST | `/auth/social/complete` | Hoàn thiện hồ sơ sau khi đăng nhập mạng xã hội và gán vai trò |
| POST | `/api/users` | Tạo trực tiếp một bản ghi người dùng |
| GET | `/api/users` | Lấy danh sách toàn bộ người dùng |
| GET | `/api/users/{userId}` | Lấy thông tin người dùng theo id |
| PUT | `/api/users/{userId}` | Cập nhật người dùng theo id |
| DELETE | `/api/users/{userId}` | Xóa người dùng theo id |
| GET | `/api/users/profile` | Lấy hồ sơ người dùng hiện tại từ Bearer token |

> Nguồn endpoint: [`src/main/java/com/example/controller/AuthController.java`](./src/main/java/com/example/controller/AuthController.java) và [`src/main/java/com/example/controller/UserController.java`](./src/main/java/com/example/controller/UserController.java)

## Running Locally

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy trên máy local
- Keycloak đang chạy local hoặc có thể truy cập từ service
- Eureka Server khả dụng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_SERVER`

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

# Build file jar trước
./mvnw clean package -DskipTests

# Build và chạy container
docker build -t user-service .
docker run --env-file .env -p 5001:5001 user-service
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
    |   |   |-- config/        # Cấu hình ứng dụng, nạp env, thuộc tính Keycloak
    |   |   |-- controller/    # API xác thực và người dùng
    |   |   |-- model/         # Entity JPA
    |   |   |-- repository/    # Tầng truy cập dữ liệu
    |   |   `-- service/       # Xử lý nghiệp vụ và tích hợp Keycloak
    |   `-- resources/
    |       `-- application.yaml
    `-- test/
        `-- java/com/example/
```

## Environment Variables

Ứng dụng sẽ nạp biến môi trường từ `.env` khi khởi động và cũng hỗ trợ ghi đè bằng Spring properties.

| Variable | Description | Default |
|----------|-------------|---------|
| `EUREKA_SERVER` | Host của Eureka server dùng trong `defaultZone` | `localhost` |
| `KEYCLOAK_BASE_URL` | Base URL của Keycloak | `http://localhost:8080` |
| `KEYCLOAK_REALM` | Realm của Keycloak | `master` |
| `KEYCLOAK_CLIENT_ID` | Client id dùng để lấy token | `salon-booking-client` |
| `KEYCLOAK_CLIENT_SECRET` | Client secret của Keycloak | Khai báo trong `.env` hoặc ghi đè khi chạy |
| `KEYCLOAK_USERNAME` | Tài khoản admin của Keycloak | `admin` |
| `KEYCLOAK_PASSWORD` | Mật khẩu admin của Keycloak | Khai báo trong `.env` hoặc ghi đè khi chạy |
| `KEYCLOAK_CLIENT_DB_ID` | Internal client id của Keycloak dùng để gán role | Phụ thuộc cấu hình Keycloak thực tế |

Thông tin kết nối database hiện được khai báo trong [`src/main/resources/application.yaml`](./src/main/resources/application.yaml). Hãy cập nhật tại đó hoặc ghi đè bằng cấu hình Spring khi chạy ở môi trường khác.

## Testing

Chạy test của service bằng Maven:

```bash
cd services/user-service

# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```

Hiện tại phần test tự động gồm bài kiểm tra khởi tạo Spring application context tại `src/test/java/com/example/UserServiceApplicationTests.java`.
