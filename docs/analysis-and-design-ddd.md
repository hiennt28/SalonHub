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
    participant Stripe as Stripe API
    participant Broker as RabbitMQ

    Customer->>Auth: Đăng nhập & Lấy JWT Token
    Auth-->>Customer: Trả về token
    
    Customer->>Gateway: Tìm kiếm dịch vụ (kèm Token)
    Gateway->>Salon: Truy vấn danh sách Salon/Dịch vụ
    Salon-->>Customer: Hiển thị kết quả
    
    Customer->>Booking: Yêu cầu đặt lịch (Service ID, Time Slot)
    Booking->>Booking: Khởi tạo bản ghi (Status: PENDING)
    
    Booking->>Payment: Yêu cầu tạo phiên thanh toán
    Payment->>Stripe: Create Checkout Session
    Stripe-->>Payment: Trả về Checkout URL
    Payment-->>Customer: Chuyển hướng đến Stripe Checkout UI
    
    Customer->>Stripe: Xác nhận thanh toán
    Stripe-->>Payment: Gửi Webhook (Event: checkout.session.completed)
    
    Payment-->>Booking: Xác nhận thanh toán thành công (qua Broker/API)
    
    Booking->>Booking: Cập nhật trạng thái (Status: CONFIRMED)
    Booking->>Broker: Phát sự kiện "BookingConfirmed"
    Broker-->>Salon: Thông báo cho chủ Salon cập nhật lịch
    Broker-->>Customer: Gửi thông báo xác nhận qua App/Email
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
|User|RegisterUser, AuthenticateUser|UserRegistered, UserAuthenticated|"UserId, KeycloakId, Username, Email, Role"
|Salon|SearchSalons|ServiceUpdated|"SalonId, OwnerId, Name, Address, Services[]"
|Booking|SubmitBooking, UpdateBookingStatus, CancelAppointment|BookingInitiated, BookingConfirmed, BookingCancelled|"BookingId, CustomerId, SalonId, TimeSlot, Status"
|Payment|CreateStripeSession, CompletePayment, RequestRefund|PaymentLinkGenerated, PaymentSucceeded, RefundProcessed|"PaymentId, BookingId, StripeSessionId, Amount, Status"
|Notification|QueueNotification, BroadcastNotification|NotificationQueued, NotificationPushed|"NotificationId, RecipientId, Content, Timestamp"|

### 2.4 Bounded Contexts

Draw boundaries around Aggregates that belong to the same business context. Each Bounded Context = one potential service.

| Bounded Context | Aggregates | Responsibility |
|-----------------|------------|----------------|
|Identity & Profile|User|"Quản lý định danh người dùng, phân quyền qua Keycloak và hồ sơ cá nhân."|
|Salon Management|Salon|"Quản lý thông tin cửa hàng, danh mục dịch vụ và giá cả."|
|Appointment|Booking|"Quản lý quy trình đặt lịch, kiểm tra lịch trống và trạng thái lịch hẹn."|
|Transaction|Payment|"Xử lý thanh toán qua Stripe, quản lý giao dịch và hoàn tiền."|
|Messaging|Notification|"Điều phối thông báo đa kênh (Real-time WebSocket, Email) qua RabbitMQ."|

### 2.5 Context Map

Show relationships between Bounded Contexts.

```mermaid
graph LR
    Identity[Identity Context]
    Salon[Salon Context]
    Booking[Booking Context]
    Payment[Payment Context]
    Notify[Notification Context]

    %% Relationships
    Identity -- "Open Host Service (OHS)" --> Booking
    Salon -- "Open Host Service (OHS)" --> Booking
    Booking -- "Customer/Supplier" --> Payment
    Payment -- "Published Language (Event)" --> Booking
    Payment -- "Published Language (Event)" --> Notify
    Booking -- "Published Language (Event)" --> Notify
```

**Relationship types:** Upstream/Downstream, Customer/Supplier, Conformist, Anti-Corruption Layer (ACL), Shared Kernel, Open Host Service (OHS), Published Language.

| Upstream | Downstream | Relationship Type |
|----------|------------|-------------------|
|Upstream|Downstream|Relationship Type|Description|
|Identity|Booking|OHS / PL|Cung cấp thông tin xác thực (JWT) để thực hiện đặt lịch.|
|Salon|Booking|OHS / PL|Cung cấp danh mục dịch vụ và thông tin Salon để khởi tạo Booking.|
|Booking|Payment|Customer / Supplier|Booking phụ thuộc vào kết quả thanh toán để hoàn tất chu trình.|
|Payment|Booking|Pub/Sub (Async)|Payment gửi sự kiện thành công qua Broker để Booking cập nhật trạng thái.|
|Payment/Booking|Notification|Pub/Sub (Async)|Các dịch vụ gửi sự kiện để Notification thực hiện đẩy tin realtime.|

---

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contract Design

Service Contract specification for each Bounded Context / service.
Full OpenAPI specs:
- [`docs/api-specs/notification-service.yaml`](api-specs/notification-service.yaml)
- [`docs/api-specs/booking-service.yaml`](api-specs/booking-service.yaml)
- [`docs/api-specs/payment-service.yaml`](api-specs/payment-service.yaml)

**Notification service:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|/api/notifications/user/{userId}|GET|application/json|200|
|/api/notifications/{notificationId}/read|PUT|application/json|200|
|/api/notifications/{notificationId}|DELETE|-|204|
|/api/notifications/salon-owner/salon/{salonId}|GET|application/json|200|
|/api/notifications|GET|application/json|200|
|/api/notifications|POST|application/json|200|

**Booking service:**
| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|/api/bookings|POST|application/json|202|
|/api/bookings/customer|GET|application/json|200|
|/api/bookings/salon|GET|application/json|200|
|/api/bookings/{bookingId}|GET|application/json|200|
|/api/bookings/{bookingId}|DELETE|-|200|
|/api/bookings/{bookingId}/status|PATCH|application/json|200|
|/api/bookings/slots/salon/{id}/date/{d}|GET|application/json|200|
|/api/bookings/report|GET|application/json|200|
|/api/bookings/{id}/payment-link|GET|-|"200, 202"|

**Payment service:**
|Endpoint|Method|Media Type|Response Codes|Description|
|--------|----
|/api/payments/create|POST|application/json|200|
|/api/payments/{paymentOrderId}|GET|application/json|200|
|/api/payments/proceed|PATCH|application/json|200|
|/api/payments/webhook|POST|application/json|200|
|/api/payments/refund/{bookingId}|POST|-|200|

**Service B:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|          |        |            |                |

### 3.2 Service Logic Design

Internal processing flow for each service.

**User Service (`user-service`):**

```mermaid
flowchart TD
    A[Receive HTTP Request] --> B{Request Type?}

    B -->|Signup| C[Normalize email]
    C --> D[Create account in Keycloak]
    D --> E[Assign Keycloak client role]
    E --> F[Create local user profile in PostgreSQL]
    F --> G[Request access token and refresh token from Keycloak]
    G --> H[Return AuthResponse]

    B -->|Login| I[Normalize email]
    I --> J[Validate credentials via Keycloak token endpoint]
    J --> K[Load local user by email]
    K --> L[Attach local role if found]
    L --> H

    B -->|Refresh token| M[Send refresh token grant to Keycloak]
    M --> N[Return new access token pair]

    B -->|Complete social profile| O[Validate Bearer token via Keycloak userinfo]
    O --> P[Find local user by email or create synthetic social account]
    P --> Q[Merge fullName phone role]
    Q --> R[Save profile in PostgreSQL]
    R --> S[Assign role to existing Keycloak account]
    S --> T[Return completed user profile]

    B -->|Get profile| U[Validate Bearer token via Keycloak userinfo]
    U --> V[Find local user by email]
    V --> W[Return local user profile]

    B -->|User CRUD| X[Validate input and route to UserService]
    X --> Y[Read or write PostgreSQL via UserRepository]
    Y --> Z[Return entity or confirmation message]

    D -. failure .-> EH[GlobalExceptionHandler maps validation, Keycloak, and not-found errors]
    J -. failure .-> EH
    M -. failure .-> EH
    O -. failure .-> EH
    V -. failure .-> EH
    Y -. failure .-> EH
```

- `user-service` chia logic thành hai phần chính: xác thực với Keycloak và quản lý hồ sơ người dùng cục bộ trong PostgreSQL.
- Các API `signup`, `login`, `refresh token` và `social profile completion` đều phụ thuộc vào Keycloak để xác thực hoặc gán role.
- Dữ liệu local được dùng để lưu `fullName`, `phone`, `role` và làm nguồn hồ sơ nội bộ cho các service khác qua `/api/users/**`.
- Với các API dùng JWT như `/auth/social/complete` và `/api/users/profile`, service trước hết gọi `userinfo` của Keycloak để suy ra email người dùng rồi mới truy vấn dữ liệu local.
- `GlobalExceptionHandler` chuẩn hóa lỗi validation, lỗi Keycloak, lỗi không tìm thấy user và các lỗi hệ thống khác thành JSON response thống nhất.

**Notification service:**

```mermaid
flowchart TD
    MQ[RabbitMQ: Receive Event] --> Process[Xử lý Payload sự kiện]
    Process --> DB[(Lưu Notification vào DB)]
    DB --> WS{User Online?}
    WS -->|Yes| Push[Push Real-time qua WebSocket]
    WS -->|No| Store[Lưu trạng thái chờ đọc]
    Push --> End[Kết thúc]
    Store --> End
```

**Booking service:**
```mermaid
flowchart TD
    A[User: Submit Booking] --> B{Check Slots?}
    B -->|Busy| C[Return 400 Bad Request]
    B -->|Available| D[Save Booking Status: PENDING]
    D --> E[Publish Message to RabbitMQ: 'order.created']
    E --> F[Return 202 Accepted + BookingId]
    
    subgraph Async Processing
    G[RabbitMQ] --> H[Payment Service]
    H --> I[Create Stripe Session]
    I --> J[Update Booking with Payment Link]
    end
```

**Payment service:**
```mermaid
flowchart TD
    %% Khởi đầu
    Start([Bắt đầu thanh toán]) --> ReceiveReq[Nhận yêu cầu từ Booking Service/Gateway]
    
    %% Giai đoạn 1: Khởi tạo
    subgraph Initialization [Khởi tạo giao dịch]
        ReceiveReq --> CreateOrder[(Lưu Payment Order: PENDING)]
        CreateOrder --> StripeSDK[Gọi Stripe API: Create Checkout Session]
        StripeSDK --> GetURL{Lấy được URL?}
        GetURL -- Không --> LogErr[Ghi Log lỗi & Trả về 500]
        GetURL -- Có --> SaveURL[(Lưu SessionID & URL vào DB)]
        SaveURL --> ReturnURL[Trả về Payment Link cho Frontend]
    end

    %% Giai đoạn 2: Người dùng thao tác
    ReturnURL --> UserAction[Người dùng thực hiện thanh toán trên Stripe]

    %% Giai đoạn 3: Webhook (Quan trọng nhất)
    subgraph Webhook_Processing [Xử lý Webhook từ Stripe]
        StripeEvent[Stripe gửi Webhook Event] --> VerifySig{Xác thực Chữ ký Signature?}
        VerifySig -- Sai --> Reject[Từ chối request 400]
        VerifySig -- Đúng --> CheckStatus{Loại Event?}
        
        CheckStatus -- session.completed --> Success[Cập nhật DB: SUCCESS]
        CheckStatus -- payment_failed --> Failed[Cập nhật DB: FAILED]
        CheckStatus -- expired --> Cancelled[Cập nhật DB: EXPIRED]
    end

    %% Giai đoạn 4: Đồng bộ hóa hệ thống
    Success --> PubSuccess[Publish Event: payment.success]
    Failed --> PubFail[Publish Event: payment.failed]
    
    PubSuccess -.-> RMQ{RabbitMQ}
    PubFail -.-> RMQ

    %% Kết thúc
    RMQ -.-> BK[Booking Service cập nhật trạng thái cuối]
    RMQ -.-> NT[Notification Service báo cho User]
    
    Reject --> End([Kết thúc])
    BK --> End
```

**Service B:**

```mermaid
flowchart TD
    A[Receive Request] --> B{Validate?}
    B -->|Valid| C[(Process / DB)]
    B -->|Invalid| D[Return 4xx Error]
    C --> E[Return Response]
```
