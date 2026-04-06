# Payment service

Dịch vụ quản lý thanh toán tích hợp Stripe cho hệ thống Salon Booking.

## Overview

Payment Service chịu trách nhiệm xử lý toàn bộ các giao dịch tài chính trong hệ thống. Dịch vụ này đóng vai trò là cầu nối giữa các yêu cầu đặt lịch và cổng thanh toán quốc tế Stripe.

Nghiệp vụ: Khởi tạo phiên thanh toán (Checkout), xử lý hoàn tiền (Refund), và xác nhận trạng thái thanh toán tự động qua Webhook.

Dữ liệu sở hữu: Thông tin đơn hàng thanh toán (PaymentOrder), mã giao dịch Stripe (PaymentID), trạng thái giao dịch và lịch sử thanh toán.

Tính năng chính:

- Tạo liên kết thanh toán (Payment Link) dựa trên thông tin đặt lịch.

- Lắng nghe sự kiện từ Stripe Webhook để cập nhật trạng thái đơn hàng thời gian thực.

- Xử lý hoàn tiền khi khách hàng hủy lịch (tích hợp với Booking Service).
## Tech Stack

| Component  | Choice             |
|------------|--------------------|
|Language|Java 21|
|Framework|"Spring Boot 3.x (Spring Web, Spring Data JPA)"|
|Database|PostgreSQL (PaymentServiceDB)|
|Payment Gateway|Stripe API|
|Message Broker|RabbitMQ (Nhận sự kiện tạo thanh toán)|

## API Endpoints

| Method | Endpoint      | Description          |
|--------|---------------|----------------------|
|POST|/api/payments/create|Khởi tạo link thanh toán Stripe cho một Booking.|
|GET|/api/payments/{id}|Lấy thông tin chi tiết đơn hàng thanh toán.|
|PATCH|/api/payments/proceed|Cập nhật trạng thái xử lý thanh toán thủ công.|
|POST|/api/payments/webhook|"Tiếp nhận sự kiện tự động từ Stripe (Payment Success, etc)."|
|POST|/api/payments/refund/{id}|Xử lý hoàn tiền cho một mã đặt lịch cụ thể.|

> Full API specification: [`docs/api-specs/service-a.yaml`](../../docs/api-specs/payment-service.yaml)

## Running Locally

```bash
# From project root
docker compose up payment-service --build

# Or run standalone
cd payment-service/
mvn spring-boot:run
# npm install && npm start
# pip install -r requirements.txt && uvicorn main:app
# go run main.go
# dotnet run
```

## Project Structure

```
payment-service/
├── src/main/java/com/salon/payment/
│   ├── config/             # Cấu hình RabbitMQ
│   ├── controller/         # REST Controllers xử lý Checkout, Webhook và Refund
│   ├── domain/             # Các thực thể JPA 
│   ├── event/              # Định nghĩa các sự kiện thanh toán để trao đổi giữa các service
│   ├── mapper/             # Chuyển đổi giữa Entity và DTO (PaymentMapper)
│   ├── message/            # Xử lý Logic nhận/gửi tin nhắn qua RabbitMQ
│   ├── model/              # Các đối tượng dữ liệu nội bộ phục vụ tính toán
│   ├── payload/            # Chứa các DTO (PaymentLinkResponse, UserDto, BookingDto)
│   ├── repository/         # Lớp truy vấn dữ liệu giao dịch từ PostgreSQL
│   ├── service/            # Logic nghiệp vụ: tạo đơn hàng, xử lý Stripe Webhook
│   └── PaymentServiceApplication.java   # Lớp khởi chạy dịch vụ
├── src/main/resources/
│   └── application.yml     # Cấu hình Port 5006, Stripe Keys và kết nối Eureka
├── Dockerfile              # Cấu hình đóng gói Docker Image
└── pom.xml                 # Quản lý thư viện Maven
```

## Environment Variables

| Variable   | Description         | Default   |
|------------|---------------------|-----------|
|DB_HOST|Địa chỉ máy chủ PostgreSQL|localhost|
|DB_PORT|Cổng database|5432|
|STRIPE_API_KEY|Mã bí mật kết nối Stripe API|(STRIPE_TEST_KEY_HERE)|
|STRIPE_WEBHOOK_SECRET|Mã xác thực sự kiện từ Stripe|(whsec_...)|
|SERVER_PORT|Cổng chạy dịch vụ|5006|
|EUREKA_SERVER|Địa chỉ Service Discovery|http://localhost:8761/eureka/|