# Analysis and Design — Business Process Automation Solution

> **Goal**: Analyze a specific business process and design a service-oriented automation solution (SOA/Microservices).
> Scope: 4–6 week assignment — focus on **one business process**, not an entire system.

**References:**
1. *Service-Oriented Architecture: Analysis and Design for Services and Microservices* — Thomas Erl (2nd Edition)
2. *Microservices Patterns: With Examples in Java* — Chris Richardson
3. *Bài tập — Phát triển phần mềm hướng dịch vụ* — Hung Dang (available in Vietnamese)

---

## Part 1 — Analysis Preparation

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
    
    Customer->>Booking: Yêu cầu đặt lịch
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
    Broker-->>Customer: Gửi thông báo cho khách cập nhật lịch
```

### 1.2 Existing Automation Systems

List existing systems, databases, or legacy logic related to this process.

| System Name | Type | Current Role | Interaction Method |
|-------------|------|--------------|-------------------|
|Keycloak     |IAM   |Quản lý xác thực và phân quyền tập trung|OAuth2|
|Stripe       |Payment Gateway|Xử lý giao dịch thanh toán trực tuyến|Webhooks|
|RabbitMQ     |Message Broker|Điều phối thông báo và sự kiện bất đối xứng giữa các dịch vụ|AMQP Protocol

> If none exist, state: *"None — the process is currently performed manually."*

### 1.3 Non-Functional Requirements

Non-functional requirements serve as input for identifying Utility Service and Microservice Candidates in step 2.7.


| Requirement    | Description |
|----------------|-------------|
| Performance    |Hệ thống phải phản hồi nhanh cho các tác vụ tìm kiếm và đặt lịch. Sử dụng cơ chế bất đồng bộ (RabbitMQ) để xử lý các tác vụ nặng (như gửi thông báo, xử lý thanh toán) mà không làm nghẽn luồng chính.|
| Security       |Xác thực và phân quyền tập trung qua Keycloak (OAuth2). Mọi yêu cầu từ Client phải qua API Gateway để kiểm tra JWT hợp lệ. Dữ liệu nhạy cảm như thẻ thanh toán được xử lý bảo mật qua Stripe API (PCI DSS).             |
| Scalability    |Kiến trúc Microservices cho phép mở rộng độc lập từng dịch vụ (Horizontal Scaling). Sử dụng Docker và Eureka để dễ dàng triển khai thêm các instance mới khi lưu lượng truy cập tăng cao.             |
| Availability   |Hệ thống duy trì hoạt động ổn định (Uptime > 99%). Nhờ tính chất Loose Coupling, nếu một dịch vụ (ví dụ: Salon Service) gặp sự cố, các dịch vụ khác (như User/Booking) vẫn có thể hoạt động ở mức cơ bản.             |

---

## Part 2 — REST/Microservices Modeling

### 2.1 Decompose Business Process & 2.2 Filter Unsuitable Actions

Decompose the process from 1.1 into granular actions. Mark actions unsuitable for service encapsulation.

|#|Action|Actor|Description|Suitable?|
|-|------|-----|-----------|--------|
|1|Đăng nhập hệ thống|Khách hàng|Xác thực qua Keycloak để lấy JWT.|✅|
|2|Tìm kiếm Salon/Dịch vụ|Khách hàng|Xem danh sách salon và các dịch vụ đi kèm.|✅|
|3|Chọn thợ làm tóc (Stylist)|Khách hàng|Chọn nhân viên cụ thể dựa trên cảm tính/kinh nghiệm.|❌|
|4|Kiểm tra lịch trống|Hệ thống|Kiểm tra thời gian khả dụng của Salon.|✅|
|5|Tạo đơn đặt lịch (Booking)|Khách hàng|Gửi yêu cầu đặt lịch với dịch vụ đã chọn.|✅|
|6|Tư vấn kiểu tóc trực tiếp|Nhân viên|Tư vấn cho khách khi khách đến salon (Offline).|❌|
|7|Thực hiện thanh toán|Khách hàng|Xử lý giao dịch qua Stripe.|✅|
|8|Gửi thông báo xác nhận|Hệ thống|Gửi tin nhắn đẩy (Push) tới khách.|✅|

> Actions marked ❌: manual-only, require human judgment, or cannot be encapsulated as a service.

### 2.3 Entity Service Candidates

Identify business entities and group reusable (agnostic) actions into Entity Service Candidates.

|Entity|Service Candidate|Agnostic Actions (Hành động dùng chung)|
|---|----|----|
|User|user-service|"Tạo tài khoản, quản lý quyền (Roles)."|
|Salon|salon-service|"Thêm mới salon, cập nhật địa chỉ, quản lý thông tin liên hệ."|
|Category|category-service|"Quản lý danh mục, mô tả danh mục."|
|Service|service-offering-service|"Quản lý các dịch vụ chi tiết trong danh mục, thiết lập giá tiền, mô tả dịch vụ."|
|Notification|notification-service|"Lưu lịch sử thông báo, quản lý template tin nhắn."|

### 2.4 Task Service Candidate

Group process-specific (non-agnostic) actions into a Task Service Candidate.

|Non-agnostic Action|Task Service Candidate|
|---|---|
|Điều phối đặt lịch|"booking-service (Phối hợp kiểm tra User, Salon để tạo đơn)."|
|Xử lý giao dịch tài chính|"payment-service (Tích hợp Stripe API, xử lý hoàn tiền, cập nhật trạng thái hóa đơn)."|
|Đẩy thông báo thời gian thực|notification-service (Sử dụng WebSocket và RabbitMQ để đẩy tin nhắn ngay lập tức).|

### 2.5 Identify Resources

Map entities/processes to REST URI Resources.

|Entity / Process|Resource URI|
|---|--|
|Người dùng / Tài khoản|/api/users|
|Cửa hàng Salon|/api/salons|
|Danh mục dịch vụ|/api/categories|
|Gói dịch vụ chi tiết|/api/service-offerings|
|Đơn đặt lịch|/api/bookings|
|Giao dịch thanh toán|/api/payments|
|Thông báo|/api/notifications|

### 2.6 Associate Capabilities with Resources and Methods

| Service Candidate | Capability | Resource | HTTP Method |
|-------------------|------------|----------|-------------|
|user-service|Lấy thông tin cá nhân|/api/users/me|GET|
|salon-service|Lấy danh sách salon|/api/salons|GET|
|booking-service|Tạo mới một lịch hẹn|/api/bookings|POST|
|booking-service|Hủy lịch hẹn|/api/bookings/{id}/cancel|PUT|
|payment-service|Tạo phiên thanh toán Stripe|/api/payments/checkout|POST|
|category-service|Quản lý danh mục|/api/v1/categories|POST/PUT/DELETE|
|notification-service|Đánh dấu thông báo đã đọc|/api/notifications/{id}/read|PUT|

### 2.7 Utility Service & Microservice Candidates

Based on Non-Functional Requirements (1.3) and Processing Requirements, identify cross-cutting utility logic or logic requiring high autonomy/performance.

| Candidate | Type (Utility / Microservice) | Justification |
|-----------|-------------------------------|---------------|
|API Gateway|Utility|"Đóng vai trò là điểm vào duy nhất, xử lý định tuyến (Routing), cắt ngang (Cross-cutting) như xác thực JWT và giới hạn lưu lượng (Rate limiting)."|
|Eureka Server|Utility|Giải quyết bài toán Service Discovery; giúp các service tự tìm thấy nhau trong môi trường container (Docker) mà không cần hard-code IP.|
|RabbitMQ|Utility|"Đảm bảo tính bất đồng bộ và tin cậy. Giúp hệ thống không bị nghẽn khi xử lý đồng thời việc đặt lịch, thanh toán và gửi thông báo."|
|Keycloak|Microservice (Auth)|"Cung cấp giải pháp bảo mật chuyên nghiệp (OAuth2/OIDC), giúp tách biệt logic quản lý danh tính ra khỏi logic nghiệp vụ của Salon."|
|Notification Service|Microservice|Sử dụng WebSocket để đẩy dữ liệu thời gian thực mà không làm ảnh hưởng đến hiệu năng của các dịch vụ nghiệp vụ chính như Booking.|

### 2.8 Service Composition Candidates

Interaction diagram showing how Service Candidates collaborate to fulfill the business process.

```mermaid
sequenceDiagram
    participant Client as Frontend (Spring web)
    participant GW as API Gateway (Utility)
    participant BK as Booking Service (Task)
    participant SL as Salon Service (Entity)
    participant PM as Payment Service (Entity/Task)
    participant NT as Notification Service (Utility)
    participant RMQ as RabbitMQ (Broker)

    Note over Client, RMQ: Quy trình Đặt lịch và Thanh toán

    Client->>GW: 1. POST /api/bookings (JWT Token)
    GW->>GW: 2. Verify JWT via Keycloak
    GW->>BK: 3. Forward Booking Request
    
    BK->>SL: 4. Validate Salon & Service availability (Feign)
    SL-->>BK: 5. Return Availability Status
    
    BK->>BK: 6. Create Booking (Status: PENDING)
    
    BK->>RMQ: 7. Publish "Booking Created" Event
    RMQ-->>PM: 8. Trigger Payment Process
    
    PM->>PM: 9. Generate Stripe Checkout Link
    PM-->>BK: 10. Return Payment Link (via RabbitMQ)
    
    BK-->>Client: 11. Return 201 Created + Stripe Link
    
    Note over Client, PM: Sau khi người dùng thanh toán thành công
    
    PM->>RMQ: 12. Publish "Payment Success" Event
    RMQ-->>BK: 13. Update Status to PAID
    RMQ-->>NT: 14. Trigger Notification
    
    NT->>Client: 15. Push Real-time Notification (WebSocket)
```

---

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contract Design

Service Contract specification for each service. Full OpenAPI specs:
- [`docs/api-specs/user-service.yaml`](api-specs/user-service.yaml)
- [`docs/api-specs/salon-service.yaml`](api-specs/salon-service.yaml)
- [`docs/api-specs/category-service.yaml`](api-specs/category-service.yaml)
- [`docs/api-specs/service-offering-service.yaml`](api-specs/service-offering-service.yaml)
- [`docs/api-specs/booking-service.yaml`](api-specs/booking-service.yaml)
- [`docs/api-specs/payment-service.yaml`](api-specs/payment-service.yaml)
- [`docs/api-specs/notification-service.yaml`](api-specs/notfication-service.yaml)



**Service A:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|          |        |            |                |

**Service B:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|          |        |            |                |


**User service:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|/auth/signup|POST|application/json|200, 400, 409, 500|
|/auth/login|POST|application/json|200, 400, 401, 500|
|/auth/access-token/refresh-token/{refreshToken}|GET|application/json|200, 401, 500|
|/api/users/profile|GET|application/json|200, 401, 404, 500|

**Salon service:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|/api/salons|GET|application/json|200, 500|
|/api/salons/{salonId}|GET|application/json|200, 404, 500|
|/api/salons/search|GET|application/json|200, 500|
|/api/salons/owner|GET|application/json|200, 401, 404, 500|

**Category service:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|/api/categories/salon/{salonId}|GET|application/json|200, 500|
|/api/categories/{categoryId}|GET|application/json|200, 404, 500|
|/api/categories/salon-owner/salon/{salonId}/category/{categoryId}|GET|application/json|200, 404, 500|

**Service offering service:**

| Endpoint | Method | Media Type | Response Codes |
|----------|--------|------------|----------------|
|/api/service-offering/salon/{salonId}|GET|application/json|200, 500|
|/api/service-offering/list/{ids}|GET|application/json|200, 500|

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
|Endpoint|Method|Media Type|Response Codes|
|--------|----|---|---|
|/api/payments/create|POST|application/json|200|
|/api/payments/{paymentOrderId}|GET|application/json|200|
|/api/payments/proceed|PATCH|application/json|200|
|/api/payments/webhook|POST|application/json|200|
|/api/payments/refund/{bookingId}|POST|-|200|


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


**User service:**

```mermaid
flowchart TD
    Req[Client Request] --> Action{Request Type?}
    Action -->|Signup| CreateKC[Create user in Keycloak]
    Action -->|Login| LoginKC[Get token from Keycloak]
    Action -->|Refresh Token| RefreshKC[Refresh token in Keycloak]
    Action -->|Profile| Verify[Verify Bearer Token]
    CreateKC --> Save[(Save Local User DB)]
    LoginKC --> Find[(Find Local User Role)]
    Verify --> FindProfile[(Find Local User by Email)]
    Save --> AuthRes[Return Auth Response]
    Find --> AuthRes
    RefreshKC --> AuthRes
    FindProfile --> UserRes[Return User Profile]
```


**Salon service:**

```mermaid
flowchart TD
    Req[Client Request] --> Type{Query Type?}
    Type -->|All / Detail / Search| DB[(Salon DB)]
    Type -->|Owner Salon| User[User Service: Get Profile]
    User --> DB
    DB --> Found{Found?}
    Found -->|Yes| Res[Return Salon Response]
    Found -->|No| Err[Return 404 Error]
```

**Category service:**

```mermaid
flowchart TD
    Req[Client Request] --> Type{Lookup Type?}
    Type -->|By Salon| SalonCats[(Find by salonId)]
    Type -->|By ID| Cat[(Find by categoryId)]
    Type -->|By Salon and Category| Match[(Find by salonId + categoryId)]
    SalonCats --> Res[Return Categories]
    Cat --> Res
    Match --> Res
```

**Service offering service:**

```mermaid
flowchart TD
    Req[Client Request] --> Type{Lookup Type?}
    Type -->|By Salon| SalonSvc[(Find by salonId)]
    Type -->|By IDs| IdSvc[(Find all by ids)]
    SalonSvc --> Filter{categoryId?}
    Filter -->|Yes| Apply[Filter by category]
    Filter -->|No| Res[Return Service Offerings]
    Apply --> Res
    IdSvc --> Res
```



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
```mermaid
flowchart TD
    %% [GIAI ĐOẠN 1: TIẾP NHẬN & KIỂM TRA]
    Start([User POST /api/bookings]) --> FeignCall[FeignClient: Lấy thông tin User, Salon, Services]
    
    subgraph Validation_Logic [BookingServiceImpl: Logic kiểm tra]
        FeignCall --> CheckData{Dữ liệu hợp lệ?}
        CheckData -- "Sai/Thiếu" --> ThrowErr[Throw RuntimeException]
        
        CheckData -- "Đúng" --> CheckOwner{Services thuộc Salon?}
        CheckOwner -- "Không" --> ThrowErr
        
        CheckOwner -- "Có" --> CheckTime{Trong giờ mở cửa?}
        CheckTime -- "Không" --> ThrowErr
        
        CheckTime -- "Có" --> CheckConflict{Check Trùng lịch?}
        CheckConflict -- "Bị trùng" --> RetFalse[Báo lỗi: Slot not available]
    end

    %% [GIAI ĐOẠN 2: TẠO ĐƠN & GỬI TIN]
    CheckConflict -- "Trống" --> SaveDB[Lưu Booking DB: Status = PENDING]
    
    subgraph RabbitMQ_Producers [BookingEventProducer & NotificationProducer]
        SaveDB --> SendPayEvent[Gửi PaymentCreateEvent sang payment-queue]
        SaveDB --> SendNotiEvent[Gửi BOOKING_CREATED sang notification-queue]
    end

    SendPayEvent --> Resp202[Trả về 202 Accepted & bookingId]

    %% [GIAI ĐOẠN 3: XỬ LÝ SỰ KIỆN TỪ RABBITMQ]
    subgraph RabbitMQ_Consumers [Lắng nghe sự kiện từ Payment-Service]
        %% Nhánh nhận Link
        RecLink[PaymentLinkConsumer: Nhận link thanh toán] --> SaveLink[Lưu paymentLink vào DB]
        SaveLink --> WSLink[WebSocket: Push tới /topic/payment-link/id]

        %% Nhánh CONFIRMED (Tin vui)
        RecConfirm[BookingEventConsumer: Nhận PaymentOrder SUCCESS] --> MarkConf[Hàm: markBookingConfirmed]
        MarkConf --> UpdateConf[Update DB: Status = CONFIRMED]

        %% Nhánh CANCELLED (Tin buồn từ Payment Service)
        RecCancel[BookingEventConsumer: Nhận BookingCancelEvent] --> MarkCancel[Hàm: updateBookingStatus]
    end

    %% [GIAI ĐOẠN 4: BỘ QUÉT TỰ ĐỘNG - SCHEDULER]
    subgraph Booking_Scheduler [BookingScheduler - Chạy mỗi 30s]
        Scan[Quét đơn PENDING] --> Rule1{1p & chưa có Link?}
        Rule1 -- "Đúng" --> MarkCancel
        Rule1 -- "Sai" --> Rule2{15p & có Link?}
        Rule2 -- "Đúng" --> MarkCancel
        Rule2 -- "Sai" --> Keep[Giữ nguyên PENDING]
    end

    %% [GIAI ĐOẠN 5: KẾT THÚC VÀ THÔNG BÁO]
    MarkCancel --> StatusCancel[Update DB: Status = CANCELLED]
    StatusCancel --> WSCancel[WebSocket: Push tới /topic/booking-cancelled/id]

    %% Định dạng màu sắc
    style Start fill:#f9f,stroke:#333
    style Validation_Logic fill:#f0f4ff,stroke:#01579b
    style RabbitMQ_Producers fill:#fff4dd,stroke:#d4a017
    style RabbitMQ_Consumers fill:#fff4dd,stroke:#d4a017
    style Booking_Scheduler fill:#e0f7fa,stroke:#006064
    style UpdateConf fill:#c8e6c9,stroke:#2e7d32
    style StatusCancel fill:#ffcdd2,stroke:#c62828
    style WSLink fill:#b2ebf2,stroke:#00838f
    style WSCancel fill:#b2ebf2,stroke:#00838f
    style ThrowErr fill:#ffcdd2,stroke:#c62828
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
