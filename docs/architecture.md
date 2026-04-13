# 🏗️ System Architecture

## 1. Overview

Hệ thống Salon Booking là một nền tảng dựa trên kiến trúc Microservices nhằm tự động hóa quy trình quản lý tiệm tóc và đặt lịch làm đẹp.

Vấn đề giải quyết: Loại bỏ quy trình đặt lịch thủ công, quản lý khung giờ trống theo thời gian thực, xử lý thanh toán online an toàn và thông báo tức thì cho khách hàng.

Đối tượng người dùng: Khách hàng (đặt lịch).

Thuộc tính chất lượng:

- Scalability: Các dịch vụ như booking-service hay notification-service có thể scale độc lập khi lượng truy cập tăng cao.

- Availability: Nhờ cơ chế Service Discovery (Eureka), hệ thống có khả năng tự phát hiện và loại bỏ các instance dịch vụ bị lỗi.

- Decoupling: Sử dụng RabbitMQ để tách rời logic xử lý đặt lịch và thanh toán/thông báo.

## 2. Architecture Style

Describe the architectural patterns and styles used:

[x] Microservices: Chia nhỏ hệ thống thành các dịch vụ nghiệp vụ riêng biệt.

[x] API Gateway pattern: Cửa ngõ duy nhất (Port 5000) điều phối mọi request từ bên ngoài.

[x] Event-driven / Message queue: Sử dụng RabbitMQ cho các tác vụ bất đồng bộ (Thanh toán, Thông báo).

[x] Database per service: Mỗi service sở hữu một Database riêng trong PostgreSQL để đảm bảo tính đóng gói.

[x] Service Discovery: Sử dụng Netflix Eureka để quản lý danh sách các instance dịch vụ.

## 3. System Components

| Component     | Responsibility                          | Tech Stack       | Port  |
|---------------|----------------------------------------|------------------|-------|
|Frontend|Giao diện người dùng (Web phục vụ file tĩnh)|Spring Web,Static|3000|
|Gateway|Định tuyến API, xử lý CORS, bảo mật|Spring Cloud Gateway|5000|
|Registry|Đăng ký và phát hiện dịch vụ|Spring Cloud Eureka|8761|
|User Service|Quản lý người dùng và hồ sơ cá nhân|Spring Boot, Keycloak|5001|
|Salon Service|Quản lý thông tin tiệm và danh mục|Spring Boot|5002|
|Booking Service|Quản lý lịch hẹn và thuật toán tìm Slot|Spring Boot, RabbitMQ|5005|
|Payment Service|Xử lý Stripe Checkout và Webhook|Spring Boot, Stripe SDK, RabbitMQ|5006|
|Notification|Gửi, nhận thông báo |Spring Boot, RabbitMQ|5007|
|Database|Lưu trữ dữ liệu bền vững|PostgreSQL 16|5432|
|Message Broker|Giao tiếp bất đồng bộ giữa các service|RabbitMQ|5672|

## 4. Communication Patterns

Describe how services communicate:

Synchronous (Đồng bộ):

- Frontend gọi Gateway qua REST.

- Các service gọi nhau qua OpenFeign (ví dụ: Booking gọi User để lấy profile).

Asynchronous (Bất đồng bộ):

- Booking Service phát sự kiện qua RabbitMQ khi có đặt lịch mới.

- Payment và Notification lắng nghe để xử lý ngầm.

Service Discovery: Các dịch vụ tự tìm thấy nhau qua ID đăng ký trên Eureka Server.

### Inter-service Communication Matrix


| From → To    | Gateway | Booking       | Payment        | User / Salon                 | Notification    | Database |
| ------------ | ------- | ------------- | -------------- | ---------------------------- | --------------- | -------- |
| Frontend     | REST    | -             | -              | -                            | WebSocket (/ws) | -        |
| Gateway      | -       | REST (lb://)  | REST (lb://)   | REST (lb://)                 | REST (lb://)       | -        |
| Booking      | -       | -             | RabbitMQ event | Feign (REST)                 | Event publish   | SQL      |
| Payment      | -       | Feign         | -              | Feign                        | Event publish   | SQL      |
| Notification | -       | Consume event | Consume event  | Feign (optional enrich data) | -  | SQL      |
| User / Salon | -       | Feign         | Feign          | -                            | -  | SQL      |


## 5. Data Flow

Describe the typical request flow:

```
1. Authentication: User đăng nhập qua Keycloak/Gateway để lấy JWT Token.

2. Booking Request: User gửi request đặt lịch đến Gateway -> Gateway check Token và điều hướng đến Booking Service.

3. Verification (Synchronous): Booking Service gọi User/Salon Service (qua OpenFeign) để kiểm tra sự tồn tại của khách hàng và salon.

4. Event Publishing: Booking Service lưu thông tin đặt lịch với trạng thái PENDING vào DB và đẩy sự kiện BookingCreated vào RabbitMQ.

5. Payment Processing: Payment Service tiêu thụ tin nhắn, gọi Stripe API tạo session thanh toán và trả về link cho User.

6. Webhook: Sau khi User thanh toán, Stripe gửi Webhook về cho Payment Service. 

7. Completion: Payment Service xác nhận, gửi sự kiện PaymentSuccess vào RabbitMQ để Booking Service cập nhật DB thành "CONFIRMED".

8. Real-time Notify: Notification Service nhận tin từ RabbitMQ và báo cho User về trạng thái đặt lịch
```

## 6. Architecture Diagram

> Place your diagrams in `docs/asset/` and reference them here.
>
> Recommended tools: draw.io, Mermaid, PlantUML, Excalidraw

```mermaid
graph TD
    User((User / Client)) -->|Port 3000| FE[Frontend]
    FE -->|API Call| GW[API Gateway]
    
    subgraph AUTH["Identity Provider"]
        KC[Keycloak Server]
    end
    GW <--> KC

    subgraph SERVICE["Service Ecosystem"]
        GW --> BK[Booking Service]
        GW --> US[User Service]
        GW --> SL[Salon Service]
        GW --> PM[Payment Service]
        GW --> NT[Notification Service]
        GW --> CG[Category Service]
        GW --> SO[Service Offering Service]

        BK == OpenFeign ==> US
        BK == OpenFeign ==> SL
        BK == OpenFeign ==> CG
        BK == OpenFeign ==> NT
        BK == OpenFeign ==> PM

        BK -.->|Events| RMQ[RabbitMQ]
        RMQ -.-> PM
        RMQ -.->|Notify| NT[Notification Service]
        PM -.->|Payment Update| RMQ
    end

    subgraph INFRA["Infrastructure Layer"]
    
        Eureka[Eureka Server]
        Keycloak[Keycloak Auth Server]
        RabbitMQ[(RabbitMQ Broker)]
        DB[(PostgreSQL)]

        SERVICE --- Eureka
        SERVICE --- DB
        SERVICE --- Keycloak
        SERVICE --- RabbitMQ

    end

    PM <-->|External API| Stripe[Stripe API]
```


## 7. Deployment

Toàn bộ các dịch vụ được đóng gói bằng Docker.

Quản lý và phối hợp bằng Docker Compose.

Cơ sở dữ liệu PostgreSQL được gắn Volume để đảm bảo dữ liệu không bị mất khi container khởi động lại.

Triển khai bằng một lệnh duy nhất: docker compose up --build -d

## 8. Scalability & Fault Tolerance

Độc lập: Nếu Notification Service bị lỗi, người dùng vẫn có thể đặt lịch thành công (tin nhắn sẽ nằm chờ trong RabbitMQ).

Cân bằng tải: Gateway sử dụng cơ chế Load Balancer (lb://) để phân phối request nếu một service chạy nhiều instance.

Tính nhất quán: Sử dụng trạng thái và xác nhận từ Payment Service (Webhook) để đảm bảo dữ liệu đơn hàng luôn chính xác.

Khả năng mở rộng: Dễ dàng thêm các dịch vụ mới (ví dụ: Review Service) chỉ bằng cách đăng ký nó với Eureka và cấu hình Route trên Gateway.
