# Notification Service

## Overview

Notification Service là dịch vụ chịu trách nhiệm quản lý và gửi thông báo trong hệ thống Salon Booking. Dịch vụ này hoạt động dựa trên cơ chế hướng sự kiện (Event-driven), tiếp nhận các tín hiệu từ RabbitMQ để gửi thông báo kịp thời đến người dùng.

Nghiệp vụ: Quản lý lịch sử thông báo, gửi thông báo xác nhận đặt lịch, thanh toán thành công hoặc hủy lịch.

Dữ liệu sở hữu: Danh sách thông báo (Notification), trạng thái đã đọc, nội dung, thời gian gửi và thông tin người nhận.

Tính năng:

- Lưu trữ lịch sử thông báo vào Database.
- Đẩy thông báo thời gian thực (Real-time) qua WebSocket.
- Lắng nghe các sự kiện từ các dịch vụ khác qua RabbitMQ.

## Tech Stack

| Component  | Choice             |
|------------|--------------------|
|Ngôn ngữ|Java 21|
|Framework|"Spring Boot 3.x (Spring Web, Spring Data JPA)"|
|Database|PostgreSQL (NotificationServiceDB)|
|Message Broker|RabbitMQ|
|Real-time|Spring WebSocket|
|Service Discovery|Netflix Eureka|

## API Endpoints

| Method | Endpoint      | Description          |
|--------|---------------|----------------------|
|GET|/api/notifications/user/{userId}|Lấy toàn bộ thông báo của một khách hàng (kèm thông tin đặt lịch chi tiết qua Feign Client).|
|GET|/api/notifications|Lấy danh sách tất cả thông báo hiện có trong hệ thống (dành cho Admin).|
|POST|/api/notifications|Tạo mới một thông báo thủ công.|
|PUT|/api/notifications/{notificationId}/read|Đánh dấu một thông báo cụ thể là đã đọc.|
|DELETE|/api/notifications/{notificationId}|Xóa vĩnh viễn một thông báo khỏi hệ thống.|
|GET	|/api/notifications/salon-owner/salon/{salonId}	|Lấy toàn bộ thông báo liên quan đến một Salon cụ thể (thông báo đặt lịch mới, hủy lịch, v.v.).

> Full API specification: [`docs/api-specs/notification-service.yaml`](../../docs/api-specs/notification-service.yaml)

## Running Locally

```bash
# From project root
# Chạy từ thư mục gốc của dự án
docker compose up notification-service --build
# Or run standalone (adapt to your stack)
cd notification-service/
mvn spring-boot:run
```

## Project Structure
```
notification-service/
├── src/main/java/com/salon/notification/
│   ├── config/             # Cấu hình hệ thống (RabbitMQ, WebSocket)
│   ├── controller/         # Lớp điều khiển (REST Endpoints cho Customer & Salon Owner)
│   ├── domain/             # Các đối tượng dữ liệu nội bộ
│   ├── mapper/             # Chuyển đổi dữ liệu giữa Entity và DTO (NotificationMapper)
│   ├── message/            # Xử lý tin nhắn (RabbitMQ Consumers/Listeners)
│   ├── model/              # Các thực thể JPA (Notification Entity)
│   ├── payload/dto/        # Data Transfer Objects (NotificationDto, BookingDto, SalonDto, UserDto)
│   ├── repository/         # Lớp truy vấn dữ liệu (Spring Data JPA)
│   ├── service/            # Lớp xử lý nghiệp vụ (Business Logic)
│   └── NotificationServiceApplication.java   # Lớp khởi chạy ứng dụng
├── src/main/resources/
│   └── application.yml     # Cấu hình môi trường, Database, RabbitMQ và Eureka
├── Dockerfile              # File cấu hình đóng gói container
├── pom.xml                 # Quản lý thư viện và build dự án (Maven)
└── readme.md
```

## Environment Variables

| Variable   | Description         | Default   |
|------------|---------------------|-----------|
|DB_HOST|Địa chỉ máy chủ PostgreSQL|localhost|
|DB_PORT|Cổng database|5432|
|RABBITMQ_HOST|Địa chỉ máy chủ RabbitMQ|localhost|
|EUREKA_SERVER|Địa chỉ Eureka Server|localhost|
|SERVER_PORT|Cổng chạy dịch vụ|5007|