# Frontend

## Overview

Đây là module giao diện của hệ thống Microservices đặt lịch Salon. Frontend cung cấp trải nghiệm mượt mà cho khách hàng (tìm kiếm và đặt lịch). Tất cả các tương tác với hệ thống backend đều được thực hiện thông qua API Gateway.

## Tech Stack

| Component        | Choice               |
|------------------|----------------------|
|Framework|Spring Boot 3.x (Spring Web)|
|Giao diện|HTML5, CSS3, JavaScript|
|Template Engine|Plain HTML|
|HTTP Client|JavaScript Fetch API|
|Xác thực|Keycloak|
|Công cụ Build|Maven|

## Getting Started

```bash
# From project root
docker compose up frontend --build

# Or run locally (adapt to your stack)
cd frontend/
mvn spring-boot:run
# npm install && npm run dev
# yarn && yarn dev
```

## Project Structure

```
frontend/
├── .mvn/                # Cấu hình Maven Wrapper (giúp chạy Maven không cần cài đặt)
├── target/              # Thư mục chứa các tệp đã biên dịch và file .jar sau khi build
├── src/
│   ├── main/
│   │   ├── java/        # Mã nguồn Java (FrontendApplication.java, Controllers,...)
│   │   └── resources/
│   │       ├── static/  # TÀI NGUYÊN QUAN TRỌNG: Chứa toàn bộ giao diện
│   │       │   ├── js/     # Logic xử lý phía Client (gọi API đến Gateway)
│   │       │   ├── login.html # Trang đăng nhập hệ thống
│   │       │   ├── index.html # Trang chủ chính của hệ thống
│   │       │   ├── salon-detail.html # Trang chi tiết salon
│   │       │   ├── booking.html # Trang đặt lịch
│   │       │   ├── payment.html # Trang thanh toán
│   │       │   └── notification.html # Trang thông báo
│   │       └── application.yml # Cấu hình Port (3000) và các tham số môi trường
├── Dockerfile           # Cấu hình để đóng gói Frontend thành Docker Image
├── pom.xml              # Quản lý các dependency của Spring Boot
└── readme.md            # Tài liệu hướng dẫn cho module Frontend
```

## Environment Variables

| Variable       | Description                | Default                  |
|----------------|----------------------------|--------------------------|
|server.port|Cổng chạy Frontend|3000|
|gateway.url|Địa chỉ API Gateway|http://localhost:5000|


## Build for Production

```bash
# Di chuyển vào thư mục frontend
cd frontend/

# Biên dịch và đóng gói ứng dụng (Bỏ qua chạy Unit Test nếu cần)
mvn clean package -DskipTests

# Xây dựng image từ Dockerfile
docker build -t salon-frontend .

# Khởi chạy container
docker run -p 3000:3000 salon-frontend
```

## Notes

- All API calls should go through the **API Gateway** (`gateway`), not directly to individual services.
- Configure proxy or API base URL to point to the gateway.
