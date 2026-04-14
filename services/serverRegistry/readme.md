# Server Registry (Eureka Service Discovery)

## Overview
Server Registry là thành phần trung tâm trong kiến trúc microservices của hệ thống Salon Booking, được xây dựng bằng Netflix Eureka.

Dịch vụ này chịu trách nhiệm đăng ký (register), phát hiện (discovery) và quản lý trạng thái các microservices trong hệ thống.

Thay vì hardcode địa chỉ IP/port của từng service, các service sẽ tự động đăng ký lên Eureka và giao tiếp với nhau thông qua service name.

 ## Vai trò chính
Là Service Discovery Center cho toàn bộ hệ thống microservices.
Quản lý danh sách các service đang hoạt động (up/down).
Hỗ trợ dynamic routing cho API Gateway.
Giúp các service gọi nhau thông qua tên logic thay vì IP tĩnh.

## Tech stack
| Component         | Choice                         |
| ----------------- | ------------------------------ |
| Ngôn ngữ          | Java 17                        |
| Framework         | Spring Boot 3.5.x              |
| Service Discovery | Netflix Eureka Server          |
| Architecture      | Microservices Registry Pattern |
| Communication     | HTTP (Eureka REST API nội bộ)  |

## Running Locally

```bash
# From project root
docker compose up serverRegistry --build

# Or run standalone
cd serverRegistry/
mvn spring-boot:run
# npm install && npm start
# pip install -r requirements.txt && uvicorn main:app
# go run main.go
# dotnet run
```


## Project Structure

```
serverResgistry/
├── src/main/java/com/serviceRegistry/serviceRegistry
│   └── ServiceRegistryApplication.java   # Lớp khởi chạy dịch vụ
├── src/main/resources/
│   └── application.yml     # Cấu hình Port 8761
├── Dockerfile              # Cấu hình đóng gói Docker Image
└── pom.xml                 # Quản lý thư viện Maven
```

## Environment Variables

| Variable   | Description         | Default   |
|------------|---------------------|-----------|
|EUREKA_PORT|Cổng chạy dịch vụ|8761|
|EUREKA_HOSTNAME|Tên Service Discovery|localhost|
