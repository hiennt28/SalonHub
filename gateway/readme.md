# API Gateway

## Overview

API Gateway đóng vai trò là điểm truy cập duy nhất (single entry point) cho hệ thống Đặt lịch Salon. Nó chịu trách nhiệm điều phối toàn bộ lưu lượng truy cập từ frontend và chuyển tiếp đến các dịch vụ microservices tương ứng. Gateway cũng đóng vai trò là một OAuth2 Resource Server để đảm bảo mọi yêu cầu đều được xác thực qua Keycloak.

## Responsibilities

- **Định tuyến động (Dynamic Routing)**: Sử dụng Eureka Service Discovery để tìm kiếm và điều hướng yêu cầu mà không cần cấu hình cứng (hardcode) địa chỉ IP.
- **Cân bằng tải (Load Balancing)**: Tự động phân phối lưu lượng giữa các thực thể (instances) của dịch vụ thông qua giao thức lb://.
- **Bảo mật (IAM)**: Kiểm tra và xác thực JWT Token được cấp bởi Keycloak (Realm: master).
- **Cấu hình CORS tập trung**: Xử lý CORS tại một nơi duy nhất để cho phép giao tiếp từ frontend
- **Quản lý Header**: Sử dụng bộ lọc DedupeResponseHeader để loại bỏ các header CORS bị lặp lại từ các service con (fix lỗi "multiple CORS header").

## Tech Stack

| Component  | Choice             |
|------------|--------------------|
|Framework|Spring Cloud Gateway (WebFlux)|
|Service Discovery|Netflix Eureka|
|Xác thực|OAuth2 / JWT (Keycloak)|
|Giao thức|Reactive Netty|

## Routing Table

| External Path        | Target Service | Internal URL                   |
|----------------------|----------------|--------------------------------|
|/api/bookings/**|Booking Service|lb://booking-service|
|/api/payments/**|Payment Service|lb://payment-service|
|/api/categories/**|Category Service|lb://category-service|
|/salons/\*\*, /api/salons/\*\*, /api/admin/salons/**|Salon Service|lb://salon-service|
|/api/service-offering/\*\*, /api/service-offering/salon-owner/\*\*|Service Offering Service|lb://service-offering-service|
|/auth/\*\*, /api/admin/users/\*\*, /api/users/\*\*, /users/\*\*|User Service|lb://user-service|
|/api/notifications/\*\*, /api/notifications/salon-owner/\*\*, /ws/**|Notification Service|lb://notification-service|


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
