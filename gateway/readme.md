# API Gateway

## Overview

API Gateway đóng vai trò là điểm truy cập duy nhất (single entry point) cho hệ thống Đặt lịch Salon. Nó chịu trách nhiệm điều phối toàn bộ lưu lượng truy cập từ frontend và chuyển tiếp đến các dịch vụ microservices tương ứng. Gateway cũng đóng vai trò là một OAuth2 Resource Server để đảm bảo mọi yêu cầu đều được xác thực qua Keycloak.

## Responsibilities

- **Dynamic Routing (Định tuyến động)**: Sử dụng Netflix Eureka để tự động phát hiện và định tuyến request đến các microservice mà không cần hardcode địa chỉ IP hoặc host.
- **Load Balancing (Cân bằng tải)**: Tích hợp cơ chế load balancing thông qua lb:// giúp phân phối request đồng đều giữa nhiều instance của cùng một service, tăng khả năng mở rộng và ổn định hệ thống.
- **Security & Authentication (IAM)**: Xác thực và phân quyền người dùng dựa trên JWT token do Keycloak cấp (OAuth2 Resource Server). Gateway đóng vai trò lớp bảo vệ đầu vào (entry security layer) cho toàn hệ thống.
- **Centralized CORS Management**: Cấu hình CORS tập trung tại Gateway bằng Spring Cloud Gateway, cho phép frontend (React/SPA) truy cập API an toàn từ domain khác nhau.
- **Response Header Management**: Sử dụng filter DedupeResponseHeader để loại bỏ các header CORS bị trùng lặp từ downstream services, giải quyết lỗi “multiple CORS headers” và đảm bảo response nhất quán.
- **Fault Tolerance (Resilience)**: Tích hợp Circuit Breaker (Resilience4j) để xử lý lỗi tạm thời của microservice, tránh cascade failure và cung cấp fallback response khi hệ thống gặp sự cố.

## Tech Stack

| Component         | Choice                         |
| ----------------- | ------------------------------ |
| Framework         | Spring Cloud Gateway (WebFlux) |
| Service Discovery | Netflix Eureka                 |
| Xác thực          | OAuth2 / JWT (Keycloak)        |
| Giao thức         | Reactive Netty                 |
| Resilience        | Circuit Breaker (Resilience4j) |


## Routing Table

| External Path                                                    | Target Service           | Internal URL                  | Circuit Breaker            | FALLBACK URL |
| ---------------------------------------------------------------- | ------------------------ | ----------------------------- | -------------------------- |-----|
| /api/bookings/**                                                 | Booking Service          | lb://booking-service          | bookingCircuitBreaker      | /fallback/booking-service|
| /api/payments/**                                                 | Payment Service          | lb://payment-service          | paymentCircuitBreaker      | /fallback/payment-service|
| /api/categories/**                                               | Category Service         | lb://category-service         | categoryCircuitBreaker     | /fallback/categories|
| /api/salons/**               | Salon Service            | lb://salon-service            | salonCircuitBreaker        | /fallback/salon-service|
| /api/service-offering/**   | Service Offering Service | lb://service-offering-service | serviceCircuitBreaker      | /fallback/service-offering-service|
| /auth/\**,/api/users/**         | User Service             | lb://user-service             | userCircuitBreaker         | /fallback/user-service|
| /api/notifications/\**, /ws/** | Notification Service     | lb://notification-service     | notificationCircuitBreaker | /fallback/notification-service|


## Running

```bash
# From project root
docker compose up gateway --build
```

## Configuration

The gateway uses Docker Compose networking. Services are accessible by their
service names defined in `docker-compose.yml` (e.g., `service-a`, `service-b`).

## Notes

- Use service names (not `localhost`) for upstream URLs inside Docker
- The gateway exposes port 5000 to the host
