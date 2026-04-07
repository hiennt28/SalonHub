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
    %% Định nghĩa User và Frontend
    User((Khách hàng / Chủ Salon)) --> FE[Frontend :3000]
    FE --> GW[API Gateway :5000]

    %% Service Discovery
    Discovery[Eureka Server :8761] -.-> GW
    Discovery -.-> US & SL & CT & SO & BK & PM & NT

    subgraph "Hệ thống Microservices"
        %% Các dịch vụ quản lý dữ liệu nền tảng
        subgraph "Dịch vụ Nguồn"
            US[User Service :5001]
            SL[Salon Service :5002]
            CT[Category Service :5003]
            SO[Service Offering :5004]
        end

        %% Các dịch vụ nghiệp vụ chính
        subgraph "Dịch vụ Nghiệp vụ & Sự kiện"
            BK[Booking Service :5005]
            PM[Payment Service :5006]
            NT[Notification Service :5007]
        end
    end
    
    %% Giao tiếp Gateway
    GW --> US & SL & CT & SO & BK & PM

    %% Cơ sở dữ liệu và hạ tầng bổ trợ
    subgraph "Cơ sở hạ tầng & Lưu trữ"
        %% Database cho từng service
        DB[(PostgreSQL)]
        US --- DB
        SL --- DB
        CT --- DB
        SO --- DB
        BK --- DB
        PM --- DB
        NT --- DB

        %% Bảo mật và Thanh toán bên thứ 3
        KC[Keycloak Auth] --- US
        ST[Stripe API] --- PM
        
        %% Message Broker
        RMQ{RabbitMQ}
    end

    %% Luồng giao tiếp nội bộ (Inter-service Communication)
    BK -- "Feign Client" --> US & SL & SO
    SO -- "Feign Client" --> CT
    
    %% Luồng sự kiện (Event-driven)
    BK -- "Publish Events" --> RMQ
    RMQ -- "Payment Queue" --> PM
    RMQ -- "Notify Queue" --> NT
    PM -- "Refund/Success Event" --> RMQ

    %% Ghi chú các công nghệ chính trên sơ đồ
    style KC fill:#f9f,stroke:#333,stroke-width:2px
    style ST fill:#6772e5,stroke:#fff,color:#fff
    style RMQ fill:#ff6600,stroke:#fff,color:#fff
    style Discovery fill:#6db33f,stroke:#fff,color:#fff
```

| Component     | Responsibility | Tech Stack | Port |
|---------------|----------------|------------|------|
|**Frontend**|Giao diện người dùng|HTML/CSS/JS (Spring Web)|3000|
|**Gateway**|Định tuyến & Bảo mật|Spring Cloud Gateway|5000|
|**user-service**|Quản lý user|"Spring Boot, PostgreSQL, Keycloak"|5001|
|**salon-service**|Quản lý salon|"Spring Boot, PostgreSQL"|5002|
|**category-service**|Quản lý các danh mục ở salon|"Spring Boot, PostgreSQL"|5003|
|**service-offering-service**|Quản lý các dịch vụ ở salon|"Spring Boot, PostgreSQL"|5004|
|**booking-service**|Quản lý đặt lịch|"Spring Boot, PostgreSQL, RabbitMQ"|5005|
|**payment-service**|Thanh toán Stripe & Refund|"Spring Boot, Stripe API, RabbitMQ"|5006|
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