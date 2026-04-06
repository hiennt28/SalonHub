# Salon Booking System (Microservices)
Hệ thống quản lý đặt lịch làm đẹp trực tuyến được xây dựng trên kiến trúc Microservices, giúp tối ưu hóa quy trình đặt chỗ, thanh toán và thông báo thời gian thực.

---

## Team Members

| Name | Student ID | Role | Contribution |
|------|------------|------|-------------|
|      |            |      |             |

---

## Business Process

*(Summarize the business process being automated — domain, actors, scope)*
Quy trình nghiệp vụ (Business Process)
Hệ thống tự động hóa quy trình đặt lịch tại Salon:

Khách hàng: Tìm kiếm dịch vụ, chọn khung giờ trống, thực hiện đặt lịch và thanh toán trực tuyến qua Stripe. Nhận thông báo xác nhận ngay lập tức.

Chủ Salon: Quản lý danh sách lịch hẹn, theo dõi trạng thái thanh toán và xem báo cáo doanh thu theo thời gian thực.

Phạm vi: Xử lý từ khâu xác thực tài khoản sau đó user chọn dịch vụ, thanh toán (payment gateway) rồi gửi thông báo (notification).

---

## Architecture

```mermaid
graph TD
    U[Khách hàng / Chủ Salon] --> FE[Frontend :3000]
    FE --> GW[API Gateway :5000]
    
    subgraph "Dịch vụ lõi"
        GW --> BK[Booking Service :5005]
        GW --> PM[Payment Service :5006]
        GW --> NT[Notification Service :5007]
    end

    subgraph "Cơ sở hạ tầng"
        BK --> DB1[(PostgreSQL: BookingDB)]
        PM --> DB2[(PostgreSQL: PaymentDB)]
        NT --> DB3[(PostgreSQL: NotificationDB)]
        
        BK -- "Publish Payment Event" --> RMQ[RabbitMQ]
        RMQ -- "Consume Event" --> PM
        RMQ -- "Notification Event" --> NT
        
        BK -- "Feign Client" --> USER[User Service]
        BK -- "Feign Client" --> SLN[Salon Service]
    end

    Discovery[Eureka Server :8761] -.-> GW & BK & PM & NT
```

| Component     | Responsibility | Tech Stack | Port |
|---------------|----------------|------------|------|
|**Frontend**|Giao diện người dùng|HTML/CSS/JS (Spring Web)|3000|
|**Gateway**|Định tuyến & Bảo mật|Spring Cloud Gateway|5000|
|**user-service**|Quản lý user|"Spring Boot, PostgreSQL, Keycloak"|5001|
|**salon-service**|Quản lý salon|"Spring Boot, PostgreSQL"|5002|
|**category-service**|Quản lý các danh mục ở salon|"Spring Boot, PostgreSQL"|5003|
|**service-offering-service**|Quản lý các dịch vụ ở salon|"Spring Boot, PostgreSQL"|5004|
|**booking-service**|Quản lý đặt lịch|"Spring Boot, PostgreSQL"|5005|
|**payment-service**|Thanh toán Stripe & Refund|"Spring Boot, Stripe API"|5006|
|**notification-service**|Thông báo & WebSocket|"Spring Boot, RabbitMQ"|5007|
|**serverRegistry**|Đăng ký & Phát hiện dịch vụ|Spring Cloud Eureka|8761|

> Full documentation: [`docs/architecture.md`](docs/architecture.md) · [`docs/analysis-and-design-ddd.md`](docs/analysis-and-design-ddd.md)

---

## Getting Started

```bash
# Clone and initialize
git clone <your-repo-url>
cd <project-folder>
cp .env.example .env

# Build and run
docker compose up --build
```

### Verify

```bash
curl http://localhost:8761          # Eureka Dashboard (Xem các service đã đăng ký chưa)
curl http://localhost:5000/health    # API Gateway Health
curl http://localhost:5005/health    # Booking Service Health
```

---

## API Documentation

- [Service A — OpenAPI Spec](docs/api-specs/service-a.yaml)
- [Service B — OpenAPI Spec](docs/api-specs/service-b.yaml)

---

## License

This project uses the [MIT License](LICENSE).

> Template by [Hung Dang](https://github.com/hungdn1701) · [Template guide](GETTING_STARTED.md)