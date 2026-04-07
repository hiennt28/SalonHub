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

| # | Action | Actor | Description | Suitable? |
|---|--------|-------|-------------|-----------|
|   |        |       |             | ✅ / ❌    |

> Actions marked ❌: manual-only, require human judgment, or cannot be encapsulated as a service.

### 2.3 Entity Service Candidates

Identify business entities and group reusable (agnostic) actions into Entity Service Candidates.

| Entity | Service Candidate | Agnostic Actions |
|--------|-------------------|------------------|
|        |                   |                  |

### 2.4 Task Service Candidate

Group process-specific (non-agnostic) actions into a Task Service Candidate.

| Non-agnostic Action | Task Service Candidate |
|---------------------|------------------------|
|                     |                        |

<<<<<<< HEAD
| Service     | Responsibility              | Type          |
|-------------|-----------------------------|---------------|
| User Service| User management & authentication | Entity / Task |
| Service A   | *(e.g., User management)*   | Entity / Task |
| Service B   | *(e.g., Order processing)*  | Entity / Task |
| Gateway     | API routing & aggregation   | Utility       |
=======
### 2.5 Identify Resources
>>>>>>> 68edb5065edb2f0cf50ad0905a77d9285e354d6b

Map entities/processes to REST URI Resources.

<<<<<<< HEAD
**User service:**
| Capability              | Method | Endpoint                                   | Input                           | Output                  |
|-------------------------|--------|--------------------------------------------|---------------------------------|-------------------------|
| Register user           | POST   | `/auth/signup`                             | `SignupDto`                     | `AuthApiResponse`       |
| Authenticate user       | POST   | `/auth/login`                              | `LoginDto`                      | `AuthApiResponse`       |
| Refresh access token    | GET    | `/auth/access-token/refresh-token/{token}` | `refreshToken` path param       | `AuthApiResponse`       |
| Get current user profile| GET    | `/api/users/profile`                       | `Authorization` header          | `User`                  |
| Manage users            | CRUD   | `/api/users`, `/api/users/{userId}`        | body / path param / JWT if needed | `User` / confirmation |

**Service A:**
| Capability          | Method | Endpoint        | Input              | Output            |
|---------------------|--------|-----------------|--------------------|--------------------|
| List items          | GET    | `/items`        | query params       | Item[]             |
| Create item         | POST   | `/items`        | ItemCreate body    | Item               |
=======
| Entity / Process | Resource URI |
|------------------|--------------|
|                  |              |
>>>>>>> 68edb5065edb2f0cf50ad0905a77d9285e354d6b

### 2.6 Associate Capabilities with Resources and Methods

| Service Candidate | Capability | Resource | HTTP Method |
|-------------------|------------|----------|-------------|
|                   |            |          |             |

### 2.7 Utility Service & Microservice Candidates

Based on Non-Functional Requirements (1.3) and Processing Requirements, identify cross-cutting utility logic or logic requiring high autonomy/performance.

| Candidate | Type (Utility / Microservice) | Justification |
|-----------|-------------------------------|---------------|
|           |                               |               |

### 2.8 Service Composition Candidates

Interaction diagram showing how Service Candidates collaborate to fulfill the business process.

```mermaid
sequenceDiagram
    participant Client
    participant TaskService
    participant EntityServiceA
    participant EntityServiceB
    participant UtilityService

    Client->>TaskService: (fill in)
    TaskService->>EntityServiceA: (fill in)
    EntityServiceA-->>TaskService: (fill in)
    TaskService->>EntityServiceB: (fill in)
    EntityServiceB-->>TaskService: (fill in)
    TaskService-->>Client: (fill in)
```

---

## Part 3 — Service-Oriented Design

### 3.1 Uniform Contract Design

Service Contract specification for each service. Full OpenAPI specs:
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

<<<<<<< HEAD
```
=======
```mermaid
flowchart TD
    A[Receive Request] --> B{Validate?}
    B -->|Valid| C[(Process / DB)]
    B -->|Invalid| D[Return 4xx Error]
    C --> E[Return Response]
```
>>>>>>> 68edb5065edb2f0cf50ad0905a77d9285e354d6b
