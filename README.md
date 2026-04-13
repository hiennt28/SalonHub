# Salon Booking System (Microservices)
Hệ thống quản lý đặt lịch làm đẹp trực tuyến được xây dựng trên kiến trúc Microservices, giúp tối ưu hóa quy trình đặt chỗ, thanh toán và thông báo thời gian thực.

---

## Team Members

| Name | Student ID | Role | Contribution |
|------|------------|------|-------------|
|      |            |      |             |
|Nguyễn Thị Hiền|B22DCCN289|Core Business|salon service, category service, service offering service, user service|
|Vương Thu Thảo|B22DCCN805|Infrastructure|eureka server, gateway, notification service|
|Nguyễn Thị Thu Phương|B22DCCN637|Core Transaction|booking-service, payment-service|
---

## Business Process

Quy trình nghiệp vụ (Business Process) của hệ thống tự động hóa quy trình đặt lịch tại Salon:

Khách hàng: Đăng nhập, tìm salon, tìm dịch vụ, chọn khung giờ trống, thực hiện đặt lịch và thanh toán trực tuyến qua Stripe. Nhận thông báo xác nhận ngay lập tức.

Phạm vi: Xử lý từ khâu xác thực tài khoản sau đó khách hàng thực hiện đặt lịch, thanh toán rồi nhận về thông báo.

---

## Architecture

```mermaid
graph TD

    %% =======================
    %% CLIENT LAYER
    %% =======================
    User((User)) --> FE[Frontend :3000]
    FE --> GW[API Gateway :5000]

    %% =======================
    %% DISCOVERY
    %% =======================
    Discovery[Eureka :8761]
    GW -.-> Discovery

    %% =======================
    %% MICROSERVICES
    %% =======================
    subgraph MICROSERVICES

        subgraph CORE
            US[User :5001]
            SL[Salon :5002]
            CT[Category :5003]
            SO[Service Offering :5004]
        end

        subgraph BUSINESS
            BK[Booking :5005]
            PM[Payment :5006]
            NT[Notification :5007]
        end

    end

    %% Gateway routing (tách riêng từng dòng để tránh chồng)
    GW --> US
    GW --> SL
    GW --> CT
    GW --> SO
    GW --> BK
    GW --> PM
    GW --> NT

    %% Discovery register
    Discovery -.-> US
    Discovery -.-> SL
    Discovery -.-> CT
    Discovery -.-> SO
    Discovery -.-> BK
    Discovery -.-> PM
    Discovery -.-> NT

    %% =======================
    %% INFRASTRUCTURE
    %% =======================
    subgraph INFRA

        DB[(PostgreSQL)]
        RMQ{RabbitMQ}
        KC[Keycloak]
        ST[Stripe]

    end

    %% DB connections (tách riêng)
    US --- DB
    SL --- DB
    CT --- DB
    SO --- DB
    BK --- DB
    PM --- DB
    NT --- DB

    %% External services
    US --- KC
    PM --- ST

    %% =======================
    %% FEIGN CALLS
    %% =======================
    BK --> US
    BK --> SL
    BK --> CT
    BK --> SO
    BK --> PM

    SO --> CT

    %% =======================
    %% EVENT FLOW (RÚT GỌN)
    %% =======================
    BK -->|event| RMQ
    RMQ --> PM
    PM -->|payment link| RMQ
    RMQ --> BK

    PM -->|booking event| RMQ
    RMQ --> NT

    NT -->|notify| FE
```

| Component     | Responsibility | Tech Stack | Port |
|---------------|----------------|------------|------|
|**Frontend**|Giao diện người dùng|HTML/CSS/JS (Spring Web)|3000|
|**Gateway**|Định tuyến|Spring Cloud Gateway|5000|
|**user-service**|Quản lý user|Spring Boot, PostgreSQL, Keycloak|5001|
|**salon-service**|Quản lý salon|Spring Boot, PostgreSQL|5002|
|**category-service**|Quản lý các danh mục ở salon|Spring Boot, PostgreSQL|5003|
|**service-offering-service**|Quản lý các dịch vụ ở salon|Spring Boot, PostgreSQL|5004|
|**booking-service**|Quản lý đặt lịch|Spring Boot, PostgreSQL, RabbitMQ|5005|
|**payment-service**|Thanh toán|Spring Boot, Stripe API, PostgreSQL, RabbitMQ|5006|
|**notification-service**|Thông báo|Spring Boot, PostgreSQL RabbitMQ|5007|
|**serverRegistry**|Đăng ký & Phát hiện dịch vụ|Spring Cloud Eureka|8761|

> Full documentation: [`docs/architecture.md`](docs/architecture.md) 

---

## Getting Started

```bash
# Clone and initialize
git clone https://github.com/jnp2018/mid-project-805637289.git
cp .env.example .env

# Build and run
docker compose up --build
```

### Verify

```bash
curl http://localhost:8761           # Eureka Dashboard (Xem các service đã đăng ký chưa)
curl http://localhost:5000/health    # API Gateway Health
curl http://localhost:5001/health    # user service health
curl http://localhost:5002/health    # salon service health   
curl http://localhost:5003/health    # category service health
curl http://localhost:5004/health    # service offering service health
curl http://localhost:5005/health    # booking Service Health
curl http://localhost:5006/health    # payment service health
curl http://localhost:5007/health    # notification service health
```

---

## API Documentation

- [User Service — OpenAPI Spec](docs/api-specs/user-service.yaml)
- [Salon Service — OpenAPI Spec](docs/api-specs/salon-service.yaml)
- [Category Service — OpenAPI Spec](docs/api-specs/category-service.yaml)
- [Service offering Service — OpenAPI Spec](docs/api-specs/service-offering-service.yaml)
- [Booking Service — OpenAPI Spec](docs/api-specs/booking-service.yaml)
- [Payment Service — OpenAPI Spec](docs/api-specs/payment-service.yaml)
- [Notification Service — OpenAPI Spec](docs/api-specs/notification-service.yaml)
---

## License

This project uses the [MIT License](LICENSE).

> Template by [Hung Dang](https://github.com/hungdn1701) · [Template guide](GETTING_STARTED.md)
