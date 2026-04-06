# Analysis and Design — Domain-Driven Design Approach

**References:**
1. *Domain-Driven Design: Tackling Complexity in the Heart of Software* — Eric Evans
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Bài tập — Phát triển phần mềm hướng dịch vụ* — Hung Dang (available in Vietnamese)

---

## Part 1 — Domain Discovery

### 1.1 Business Process Definition

Describe or diagram the high-level Business Process to be automated.

- **Domain**: Đặt lịch hẹn 
- **Business Process**: Xác thực tài khoản, tìm kiếm dịch vụ, đặt lịch hẹn, thanh toán trực tuyến và điều phối thông báo trạng thái lịch hẹn.
- **Actors**:

    * Customer (Khách hàng): Tìm kiếm dịch vụ, đặt lịch, quản lý lịch hẹn và thực hiện thanh toán qua Stripe.

    * Salon Owner (Chủ Salon): Xem lịch hẹn, có thể hủy lịch hẹn và hoàn tiền

    * System (Hệ thống): Điều phối dữ liệu giữa các dịch vụ, gửi thông báo và xác thực giao dịch qua Stripe.
- **Scope**: Quy trình bắt đầu từ khi Khách hàng chọn lịch hẹn dịch vụ tại một Salon cụ thể và kết thúc khi hệ thống ghi nhận thanh toán thành công và cập nhật trạng thái lịch hẹn.

**Process Diagram:**

*(Insert BPMN, flowchart, or image into `docs/asset/` and reference here)*
```mermaid
sequenceDiagram
    autonumber
    actor Customer
    participant Gateway as API Gateway
    participant Auth as Keycloak
    participant Salon as Salon Service
    participant Booking as Booking Service
    participant Payment as Payment Service
    participant Broker as RabbitMQ

    Customer->>Auth: Đăng nhập & Lấy JWT Token
    Auth-->>Customer: Trả về token
    Customer->>Gateway: Tìm kiếm dịch vụ (kèm Token)
    Gateway->>Salon: Truy vấn danh sách Salon/Dịch vụ
    Salon-->>Customer: Hiển thị kết quả
    
    Customer->>Booking: Yêu cầu đặt lịch (Service ID, Time Slot)
    Booking->>Booking: Khởi tạo bản ghi (Status: PENDING)
    
    Booking->>Payment: Khởi tạo giao dịch thanh toán
    Payment-->>Customer: Chuyển hướng đến Stripe Checkout
    
    Customer->>Payment: Hoàn tất thanh toán thẻ
    Payment-->>Booking: Xác nhận thanh toán
    
    Booking->>Booking: Cập nhật trạng thái (Status: CONFIRMED)
    Booking->>Broker: Phát sự kiện "Confirmed"
    Broker-->>Salon: Thông báo cho chủ Salon
    Broker-->>Customer: Gửi thông báo xác nhận
```

### 1.2 Existing Automation Systems

| System Name | Type | Current Role | Interaction Method |
|-------------|------|--------------|-------------------|
|Keycloak     |IAM   |Quản lý xác thực và phân quyền tập trung|OAuth2|
|Stripe       |Payment Gateway|Xử lý giao dịch thanh toán trực tuyến|Webhooks|
|RabbitMQ     |Message Broker|Điều phối thông báo và sự kiện bất đối xứng giữa các dịch vụ|AMQP Protocol

> If none exist, state: *"None — the process is currently performed manually."*

### 1.3 Non-Functional Requirements

| Requirement    | Description |
|----------------|-------------|
| Performance    |Hệ thống phải phản hồi nhanh cho các tác vụ tìm kiếm và đặt lịch. Sử dụng cơ chế bất đồng bộ (RabbitMQ) để xử lý các tác vụ nặng (như gửi thông báo, xử lý thanh toán) mà không làm nghẽn luồng chính.|
| Security       |Xác thực và phân quyền tập trung qua Keycloak (OAuth2). Mọi yêu cầu từ Client phải qua API Gateway để kiểm tra JWT hợp lệ. Dữ liệu nhạy cảm như thẻ thanh toán được xử lý bảo mật qua Stripe API (PCI DSS).             |
| Scalability    |Kiến trúc Microservices cho phép mở rộng độc lập từng dịch vụ (Horizontal Scaling). Sử dụng Docker và Eureka để dễ dàng triển khai thêm các instance mới khi lưu lượng truy cập tăng cao.             |
| Availability   |Hệ thống duy trì hoạt động ổn định (Uptime > 99%). Nhờ tính chất Loose Coupling, nếu một dịch vụ (ví dụ: Salon Service) gặp sự cố, các dịch vụ khác (như User/Booking) vẫn có thể hoạt động ở mức cơ bản.             |

---

## Part 2 — Strategic Domain-Driven Design

### 2.1 Event Storming — Domain Events

List Domain Events in chronological order as they occur in the business process.
Format: past tense (e.g., "OrderPlaced", "PaymentReceived").

| # | Domain Event | Triggered By | Description |
|---|-------------|--------------|-------------|
|1|UserRegistered|Customer|Người dùng đăng ký tài khoản thành công qua Keycloak và được đồng bộ vào user-service.|
|2|UserAuthenticated|Customer|Khách hàng đăng nhập thành công và nhận JWT Token từ Keycloak.|
|3|BookingInitiated|Customer|Khách hàng chọn dịch vụ/giờ và gửi yêu cầu. Bản ghi đặt lịch được tạo với trạng thái PENDING.|
|4|PaymentLinkGenerated|Payment Service|Hệ thống tạo thành công phiên thanh toán Stripe và gửi liên kết cho khách hàng.|
|5|PaymentSucceeded|Stripe Webhook|Stripe xác nhận giao dịch thanh toán của khách hàng đã hoàn tất thành công.|
|6|BookingConfirmed|Booking Service|Sau khi nhận sự kiện thanh toán thành công, trạng thái lịch hẹn được chuyển sang CONFIRMED.|
|7|NotificationQueued|Payment Service|Một thông báo được đẩy vào RabbitMQ để chuẩn bị gửi tới khách hàng/chủ salon.|
|8|NotificationPushed|Notification Service|Thông báo được gửi realtime tới ứng dụng khách thông qua kết nối WebSocket.|
|9|BookingCancelled|Salon Owner|Chủ salon thực hiện lệnh hủy lịch hẹn thông qua API quản lý.|
|10|RefundProcessed|Payment Service|Hệ thống gọi thành công Stripe API để hoàn tiền cho khách hàng sau khi hủy lịch.|

### 2.2 Commands and Actors

What Commands trigger those Domain Events, and who issues them?

| Command | Actor | Triggers Event(s) |
|---------|-------|--------------------|
|RegisterUser|Customer|UserRegistered|
|AuthenticateUser|Customer|UserAuthenticated|
|SubmitBooking|Customer|BookingInitiated|
|CreateStripeSession|Booking Service|PaymentLinkGenerated|
|CompletePayment|Customer|PaymentSucceeded|
|UpdateBookingStatus|Payment Service|BookingConfirmed|
|QueueNotification|Payment Service|NotificationQueued|
|BroadcastNotification|Notification Service|NotificationPushed|
|CancelAppointment|Salon Owner|BookingCancelled|
|RequestRefund|Payment Service|RefundProcessed|


### 2.3 Aggregates

Group related Commands and Events around the business entities (Aggregates) they operate on.

| Aggregate | Commands | Domain Events | Owned Data |
|-----------|----------|---------------|------------|
|           |          |               |            |

### 2.4 Bounded Contexts

Draw boundaries around Aggregates that belong to the same business context. Each Bounded Context = one potential service.

| Bounded Context | Aggregates | Responsibility |
|-----------------|------------|----------------|
|                 |            |                |

### 2.5 Context Map

Show relationships between Bounded Contexts.

```mermaid
graph LR
    BC1[Context A] -- "relationship" --> BC2[Context B]
    BC1 -- "relationship" --> BC3[Context C]
```

**Relationship types:** Upstream/Downstream, Customer/Supplier, Conformist, Anti-Corruption Layer (ACL), Shared Kernel, Open Host Service (OHS), Published Language.

| Upstream | Downstream | Relationship Type |
|----------|------------|-------------------|
|          |            |                   |

---

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contract Design

Service Contract specification for each Bounded Context / service.
Full OpenAPI specs:
- [`docs/api-specs/service-a.yaml`](api-specs/service-a.yaml)
- [`docs/api-specs/service-b.yaml`](api-specs/service-b.yaml)

**Service A:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|          |        |            |                |

**Service B:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|          |        |            |                |

### 3.2 Service Logic Design

Internal processing flow for each service.

**Service A:**

```mermaid
flowchart TD
    A[Receive Request] --> B{Validate?}
    B -->|Valid| C[(Process / DB)]
    B -->|Invalid| D[Return 4xx Error]
    C --> E[Return Response]
```

**Service B:**

```mermaid
flowchart TD
    A[Receive Request] --> B{Validate?}
    B -->|Valid| C[(Process / DB)]
    B -->|Invalid| D[Return 4xx Error]
    C --> E[Return Response]
```
