# Category Service

> Dịch vụ quản lý category của từng salon trong hệ thống SalonHub.

## Tổng quan

Service này phụ trách:

- Lưu trữ dữ liệu category trong PostgreSQL
- Cung cấp danh sách category theo salon
- Cung cấp chi tiết category theo id
- Cung cấp endpoint nội bộ để kiểm tra category có thuộc một salon cụ thể hay không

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
| GET | `/api/categories/salon/{salonId}` | Lấy toàn bộ category của một salon |
| GET | `/api/categories/{categoryId}` | Lấy chi tiết category theo id |
| GET | `/api/categories/salon-owner/salon/{salonId}/category/{categoryId}` | Lấy category theo `salonId` và `categoryId` |

## Chạy cục bộ

### Yêu cầu trước khi chạy

- Java 21
- Maven Wrapper (`mvnw` / `mvnw.cmd`)
- PostgreSQL đang chạy local
- Eureka Server sẵn sàng tại `http://localhost:8761/eureka/` hoặc được cấu hình qua `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE`

### Chạy bằng Maven

```bash
cd services/category-service

# Windows
mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```

Mặc định service chạy ở cổng `5003`.

### Chạy bằng Docker

```bash
cd services/category-service

./mvnw clean package -DskipTests
docker build -t category-service .
docker run -e SPRING_DATASOURCE_URL=jdbc:postgresql://host.docker.internal:5432/CategoryServiceDB -e EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE=http://host.docker.internal:8761/eureka/ -p 5003:5003 category-service
```

## Cấu trúc thư mục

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

## Biến môi trường

| Biến | Mô tả | Mặc định |
|------|------|----------|
| `SPRING_DATASOURCE_URL` | JDBC URL của PostgreSQL | `jdbc:postgresql://localhost:5432/CategoryServiceDB` |
| `SPRING_DATASOURCE_USERNAME` | Tài khoản PostgreSQL | `postgres` |
| `SPRING_DATASOURCE_PASSWORD` | Mật khẩu PostgreSQL | `123456` |
| `EUREKA_CLIENT_SERVICE_URL_DEFAULTZONE` | URL của Eureka server | `http://localhost:8761/eureka/` |

## Kiểm thử

```bash
cd services/category-service

# Windows
mvnw.cmd test

# macOS / Linux
./mvnw test
```
