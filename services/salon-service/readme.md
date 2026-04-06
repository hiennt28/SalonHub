# Salon Service

> Dịch vụ quản lý thông tin salon, hồ sơ salon theo chủ sở hữu và chức năng tìm kiếm salon trong hệ thống SalonHub.

## Overview

Dịch vụ này chịu trách nhiệm lưu trữ và cung cấp dữ liệu salon cho frontend và các service khác.

- Sở hữu dữ liệu salon trong PostgreSQL.
- Hỗ trợ tạo salon mới gắn với chủ salon hiện tại thông qua Bearer token.
- Cho phép chủ salon cập nhật thông tin salon của chính mình.
- Cung cấp các API lấy danh sách salon, chi tiết salon, tìm kiếm salon và lấy salon theo owner.
- Tích hợp với `user-service` qua OpenFeign để xác định người dùng hiện tại từ access token.

## Tech Stack

| Component | Choice |
|-----------|--------|
| Language | Java 21 |
| Framework | Spring Boot 3.5.3 |
| Database | PostgreSQL |
| Discovery | Eureka Client |
| Client Communication | OpenFeign |
| Build Tool | Maven |

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/salons` | Tạo salon mới cho chủ salon hiện tại |
| PATCH | `/api/salons/{salonId}` | Cập nhật thông tin salon theo `salonId` nếu đúng chủ sở hữu |
| GET | `/api/salons` | Lấy danh sách toàn bộ salon |
| GET | `/api/salons/{salonId}` | Lấy chi tiết salon theo id |
| GET | `/api/salons/search?city={keyword}` | Tìm salon theo từ khóa, hiện đang dò trên `city`, `name` và `address` |
| GET | `/api/salons/owner` | Lấy salon của chủ salon hiện tại từ Bearer token |



## Running Locally

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy trên máy local
- Eureka Server khả dụng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_SERVER`
- `user-service` phải hoạt động và được đăng ký với Eureka để các API cần xác thực có thể lấy thông tin owner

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

# Build file jar trước
./mvnw clean package -DskipTests

# Build và chạy container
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
    |   |   |-- controller/    # API quản lý salon
    |   |   |-- exception/     # Exception nghiệp vụ
    |   |   |-- mapper/        # Chuyển đổi entity và DTO
    |   |   |-- model/         # Entity JPA
    |   |   |-- payload/dto/   # DTO trao đổi dữ liệu
    |   |   |-- repository/    # Tầng truy cập dữ liệu
    |   |   `-- service/       # Xử lý nghiệp vụ và gọi user-service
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
| `DB_HOST` | Host của PostgreSQL | `localhost` |
| `DB_USERNAME` | Tài khoản đăng nhập PostgreSQL | `postgres` |
| `DB_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_SERVER` | Host của Eureka server dùng trong `defaultZone` | `localhost` |



## Testing

Chạy test của service bằng Maven:

```bash
cd services/salon-service

# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```


