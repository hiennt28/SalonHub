# 🏗️ System Architecture

## 1. Overview

Hệ thống Salon Booking là một nền tảng dựa trên kiến trúc Microservices nhằm tự động hóa quy trình quản lý tiệm tóc và đặt lịch làm đẹp.

Vấn đề giải quyết: Loại bỏ quy trình đặt lịch thủ công, quản lý khung giờ trống (slots) theo thời gian thực, xử lý thanh toán online an toàn và thông báo tức thì cho khách hàng.

Đối tượng người dùng: Khách hàng (đặt lịch), Chủ Salon (quản lý vận hành), Quản trị viên (quản lý hệ thống).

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
|Frontend|Giao diện người dùng (Web phục vụ file tĩnh)|"Spring Web,Static"|3000|
|Gateway|"Định tuyến API, xử lý CORS, bảo mật"|Spring Cloud Gateway|5000|
|Registry|Đăng ký và phát hiện dịch vụ|Spring Cloud Eureka|8761|
|User Service|Quản lý người dùng và hồ sơ cá nhân|"Spring Boot, Keycloak"|5001|
|Salon Service|Quản lý thông tin tiệm và danh mục|Spring Boot|5002|
|Booking Service|Quản lý lịch hẹn và thuật toán tìm Slot|Spring Boot|5005|
|Payment Service|Xử lý Stripe Checkout và Webhook|"Spring Boot, Stripe SDK"|5006|
|Notification|Gửi thông báo WebSocket/Email|"Spring Boot, RabbitMQ"|5007|
|Database|Lưu trữ dữ liệu bền vững|PostgreSQL 16|5432|
|Message Broker|Giao tiếp bất đồng bộ giữa các service|RabbitMQ|5672|

## 4. Communication Patterns

Describe how services communicate:

Synchronous (Đồng bộ):

- Frontend gọi Gateway qua REST.

- Các service gọi nhau qua OpenFeign (ví dụ: Booking gọi User để lấy profile).

Asynchronous (Bất đồng bộ):

- Booking Service phát sự kiện qua RabbitMQ khi có đơn hàng mới.

- Payment và Notification lắng nghe để xử lý ngầm.

Service Discovery: Các dịch vụ tự tìm thấy nhau qua ID đăng ký trên Eureka Server.

### Inter-service Communication Matrix

|From → To|Gateway|Booking|Payment|User/Salon|Database|
|Frontend|REST|-|-|-|-|
|Gateway|-|REST (lb)|REST (lb)|REST (lb)|-|
|Booking|-|-|RabbitMQ|Feign (REST)|SQL|
|Payment|-|Feign|-|Feign|SQL|

## 5. Data Flow

Describe the typical request flow:

```
1. Authentication: User đăng nhập qua Keycloak/Gateway để lấy JWT Token.

2. Booking Request: User gửi request đặt lịch đến Gateway -> Gateway check Token và điều hướng đến Booking Service.

3. Verification (Synchronous): Booking Service gọi User/Salon Service (qua OpenFeign) để kiểm tra sự tồn tại của khách hàng và salon.

4. Event Publishing: Booking Service lưu thông tin đặt lịch "PENDING" vào DB và đẩy sự kiện BookingCreated vào RabbitMQ.

5. Payment Processing: Payment Service tiêu thụ tin nhắn, gọi Stripe API tạo session thanh toán và trả về link cho User.

6. Real-time Notify: Notification Service nhận tin từ RabbitMQ và báo cho User qua WebSocket về trạng thái chờ thanh toán.

7. Webhook: Sau khi User thanh toán, Stripe gửi Webhook về cho Payment Service.

8. Completion: Payment Service xác nhận, gửi sự kiện PaymentSuccess vào RabbitMQ để Booking Service cập nhật DB thành "CONFIRMED" và Notification Service gửi thông báo thành công cho User.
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

        BK == OpenFeign ==> US
        BK == OpenFeign ==> SL

        BK -.->|Events| RMQ[RabbitMQ]
        RMQ -.-> PM
        RMQ -.->|Notify| NT[Notification Service]
        PM -.->|Payment Update| RMQ
    end

    subgraph INFRA["Observability & Registry"]
        Eureka[Eureka Server]
        ZP[Zipkin Server]
        
        SERVICE --- Eureka
        SERVICE --- ZP
        
        DB[(PostgreSQL)]
        SERVICE --- DB
    end

    PM <-->|External API| Stripe[Stripe API]
```

![Architecture Diagram](asset/architecture-diagram.png)

## 7. Deployment

Toàn bộ các dịch vụ được đóng gói bằng Docker.

Quản lý và phối hợp bằng Docker Compose.

Cơ sở dữ liệu PostgreSQL được gắn Volume để đảm bảo dữ liệu không bị mất khi container khởi động lại.

Triển khai bằng một lệnh duy nhất: docker compose up --build -d

## 8. Scalability & Fault Tolerance

Độc lập: Nếu Notification Service bị lỗi, người dùng vẫn có thể đặt lịch thành công (tin nhắn sẽ nằm chờ trong RabbitMQ).

Cân bằng tải: Gateway sử dụng cơ chế Load Balancer (lb://) để phân phối request nếu một service chạy nhiều instance.

Tính nhất quán: Sử dụng trạng thái PENDING và xác nhận từ Payment Service (Webhook) để đảm bảo dữ liệu đơn hàng luôn chính xác.

Khả năng mở rộng: Dễ dàng thêm các dịch vụ mới (ví dụ: Review Service) chỉ bằng cách đăng ký nó với Eureka và cấu hình Route trên Gateway.