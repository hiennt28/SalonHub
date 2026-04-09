# Booking service

## Overview

Booking Service là trung tâm điều phối (Orchestrator) của hệ thống, chịu trách nhiệm quản lý toàn bộ vòng đời của một lịch hẹn đặt chỗ tại Salon. Dịch vụ này kết nối dữ liệu từ nhiều microservices khác thông qua Feign Client và thực hiện giao tiếp bất đồng bộ qua RabbitMQ.

Nghiệp vụ chính: Khởi tạo đơn đặt lịch, kiểm tra lịch trống (slots), cập nhật trạng thái và xử lý hủy lịch/hoàn tiền.

Dữ liệu sở hữu: Thông tin đặt chỗ (Booking), Trạng thái (BookingStatus), Thời gian bắt đầu/kết thúc, Link thanh toán.

Cơ chế đặc biệt:

- Sử dụng Feign Client để tổng hợp dữ liệu từ User, Salon, và Service Offering.

- Sử dụng RabbitMQ để phát sự kiện tạo thanh toán sang Payment Service.

- Xử lý logic hoàn tiền tự động khi hủy lịch đã xác nhận.

## Tech Stack

| Component  | Choice             |
|------------|--------------------|
|Ngôn ngữ|Java 21|
|Framework|"Spring Boot 3.x (Spring Web, Spring Data JPA)"|
|Database|PostgreSQL (BookingServiceDB)|
|Giao tiếp liên dịch vụ|"OpenFeign (User, Salon, Service, Payment)"|
|Message Broker|RabbitMQ (BookingEventProducer)|
|Service Discovery|Netflix Eureka|

## API Endpoints

| Method | Endpoint      | Description          |
|--------|---------------|----------------------|
|POST|/api/bookings|Khởi tạo lịch hẹn mới và kích hoạt sự kiện thanh toán.|
|GET|/api/bookings/customer|Lấy danh sách lịch hẹn của khách hàng (dựa trên JWT).|
|GET|/api/bookings/salon|Lấy danh sách lịch hẹn của một Salon (dành cho chủ Salon).|
|GET|/api/bookings/{id}|Lấy thông tin chi tiết của một lịch hẹn.|
|PATCH|/api/bookings/{id}/status|"Cập nhật trạng thái lịch hẹn (PENDING, CONFIRMED, v.v.)."|
|GET|/api/bookings/slots/salon/{id}/date/{d}|Lấy danh sách các khung giờ đã được đặt của một ngày.|
|GET|/api/bookings/report|Xuất báo cáo thống kê cho chủ Salon.|
|GET|/api/bookings/{id}/payment-link|Lấy link thanh toán (Stripe) liên kết với lịch hẹn.|
|DELETE|/api/bookings/{id}|Hủy lịch hẹn và thực hiện hoàn tiền nếu cần thiết.|

> Full API specification: [`docs/api-specs/service-a.yaml`](../../docs/api-specs/booking-service.yaml)

## Running Locally

```bash
# From project root
docker compose up booking-service --build

# Or run standalone (adapt to your stack)
cd booking-service/
mvn spring-boot:run
# npm install && npm start
# pip install -r requirements.txt && uvicorn main:app
# go run main.go
# dotnet run
```

## Project Structure

```
booking-service/
├── src/main/java/com/salon/booking/
│   ├── config/             # Cấu hình hệ thống (WebSocket, RabbitMQ, CorsConfig)
│   ├── controller/         # REST Controllers (Xử lý Request từ Gateway)
│   ├── domain/             # Các đối tượng dữ liệu nội bộ dạng enum 
│   ├── event/              # Định nghĩa các sự kiện (Events) để gửi/nhận qua Message Broker
│   ├── mapper/             # Chuyển đổi dữ liệu giữa Entity và DTO (BookingMapper)
│   ├── message/            # Xử lý Logic gửi/nhận tin nhắn (Producers & Consumers)
│   ├── model/              # Các thực thể (Booking)
│   ├── payload/            # Chứa các DTO (Data Transfer Objects) cho Request và Response
│   ├── repository/         # Lớp truy cập cơ sở dữ liệu (Spring Data JPA)
│   ├── scheduler/          # Các tác vụ tự động (ví dụ: PaymentService bị lỗi ;tự động hủy lịch nếu hết hạn thanh toán)
│   ├── service/            # Lớp xử lý nghiệp vụ chính (Business Logic)
│   └── BookingServiceApplication.java   # Lớp khởi chạy ứng dụng
├── src/main/resources/
│   └── application.yml     # Cấu hình chi tiết 
├── Dockerfile              # File cấu hình đóng gói container
├── pom.xml                 # Quản lý dependencies (Maven)
└── readme.md
```

## Environment Variables

| Variable   | Description         | Default   |
|------------|---------------------|-----------|
|Biến môi trường|Mô tả|Giá trị mặc định|
|DB_HOST|Địa chỉ PostgreSQL|localhost|
|DB_PORT|Cổng PostgreSQL|5432|
|RABBIT_HOST|Địa chỉ RabbitMQ|localhost|
|EUREKA_SERVER|Địa chỉ Eureka Server|http://localhost:8761/eureka/|
|SERVER_PORT|Cổng chạy dịch vụ|5005|
