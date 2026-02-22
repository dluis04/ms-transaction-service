# MS Transaction Service

A microservice for the Challenge Bank platform that orchestrates money transfers between accounts, records all transactions, implements debit/credit business logic, and publishes events to Kafka.

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────┐
│                         Challenge Bank                               │
│                                                                     │
│  ┌──────────────────┐    ┌──────────────────┐    ┌───────────────┐ │
│  │ ms-customer-     │    │ ms-account-      │    │ms-transaction │ │
│  │ service          │    │ service          │    │-service       │ │
│  │ :8080            │◄───│ :8081            │◄───│ :8082         │ │
│  │ PostgreSQL :5432 │    │ PostgreSQL :5433 │    │PostgreSQL     │ │
│  └──────────────────┘    └─────────┬────────┘    │:5434          │ │
│                                    │             └───────┬───────┘ │
│                                    │                     │         │
│                               ┌────▼─────────────────────▼────┐   │
│                               │         Apache Kafka :9092     │   │
│                               │  topics: transactions.completed │   │
│                               │          transactions.failed    │   │
│                               └────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

### Service Responsibilities

| Service | Port | Responsibility |
|---------|------|----------------|
| ms-customer-service | 8080 | Customer lifecycle management |
| ms-account-service | 8081 | Account & balance management, Kafka consumer |
| ms-transaction-service | 8082 | Transaction orchestration, Kafka producer |

### Transaction Flow (Saga Pattern)

```
Client → POST /v1/transactions/transfers
         │
         ▼
[1] Validate source account (REST → account-service)
[2] Validate destination account (REST → account-service)
[3] Validate sufficient funds (REST → account-service)
[4] Create transaction record (PENDING → PROCESSING)
[5] Debit source account (REST → account-service)
[6] Credit destination account (REST → account-service)
    ├── Success → COMPLETED → Publish to transactions.completed
    └── Failure → Reverse debit → FAILED → Publish to transactions.failed
```

---

## Technology Stack

| Technology | Version | Purpose |
|------------|---------|---------|
| Java | 21 | Runtime |
| Quarkus | 3.15.3 LTS | Framework |
| Maven | 3.9+ | Build tool |
| PostgreSQL | 16 | Database |
| Apache Kafka | 7.5.x | Event streaming |
| SmallRye JWT | — | Authentication |
| Hibernate ORM + Panache | — | Persistence |
| Flyway | — | Database migrations |
| Micrometer + Prometheus | — | Metrics |
| SmallRye Health | — | Health checks |
| JUnit 5 + Mockito | — | Testing |
| JaCoCo | 0.8.12 | Code coverage |
| Docker | — | Containerization |

---

## Project Structure

```
ms-transaction-service/
├── src/
│   ├── main/
│   │   ├── java/com/challengebank/transaction/
│   │   │   ├── TransactionApplication.java
│   │   │   ├── client/                    # REST clients for account-service
│   │   │   │   ├── AccountServiceClient.java
│   │   │   │   └── dto/                   # Client DTOs
│   │   │   ├── config/
│   │   │   │   └── MetricsConfig.java     # Custom Prometheus metrics
│   │   │   ├── controller/                # REST endpoints (MVC - View layer)
│   │   │   │   ├── TransactionController.java
│   │   │   │   ├── TransferController.java
│   │   │   │   ├── HistoryController.java
│   │   │   │   └── ReportController.java
│   │   │   ├── exception/                 # Custom exceptions + global handler
│   │   │   ├── health/
│   │   │   │   └── DatabaseHealthCheck.java
│   │   │   ├── kafka/
│   │   │   │   ├── TransactionEventProducer.java
│   │   │   │   └── event/TransactionEvent.java
│   │   │   ├── logging/
│   │   │   │   └── CorrelationIdFilter.java
│   │   │   ├── mapper/
│   │   │   │   └── TransactionMapper.java # Entity ↔ DTO mapping
│   │   │   ├── model/
│   │   │   │   ├── dto/request/           # Request DTOs with Bean Validation
│   │   │   │   ├── dto/response/          # Response DTOs
│   │   │   │   ├── entity/
│   │   │   │   │   └── Transaction.java   # JPA Entity (Panache)
│   │   │   │   └── enums/                 # TransactionStatus, Type, etc.
│   │   │   ├── repository/
│   │   │   │   └── TransactionRepository.java
│   │   │   └── service/                   # Business logic (MVC - Model layer)
│   │   │       ├── TransactionService.java
│   │   │       ├── TransferService.java
│   │   │       └── ReportService.java
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── publicKey.pem              # JWT verification key
│   │       ├── privateKey.pem             # JWT signing key
│   │       └── db/migration/
│   │           └── V1.0.0__create_transaction_tables.sql
│   └── test/
│       ├── java/.../                      # Unit tests (100% coverage)
│       └── resources/application.properties
├── Dockerfile
├── docker-compose.yml
└── README.md
```

---

## Getting Started

### Prerequisites

- Java 21
- Maven 3.9+
- Docker & Docker Compose
- The `ms-account-service` running (for transfer operations)

### Running Locally (Development Mode)

```bash
# 1. Start dependencies (PostgreSQL + Kafka)
docker-compose up postgres zookeeper kafka -d

# 2. Run in development mode
./mvnw quarkus:dev
```

The service will start at http://localhost:8082

### Running with Docker Compose

```bash
# Build and run all services
docker-compose up --build

# Run in background
docker-compose up --build -d

# View logs
docker-compose logs -f ms-transaction-service
```

### Running Tests

```bash
# Run unit tests
./mvnw test

# Run with coverage report
./mvnw test jacoco:report

# Coverage report location
open target/jacoco-report/index.html
```

### Building for Production

```bash
# Build JAR
./mvnw package -DskipTests

# Build Docker image
docker build -t ms-transaction-service:latest .
```

---

## Configuration

### Environment Variables

| Variable | Default | Description |
|----------|---------|-------------|
| `QUARKUS_DATASOURCE_JDBC_URL` | `jdbc:postgresql://localhost:5434/transaction_db` | Database URL |
| `QUARKUS_DATASOURCE_USERNAME` | `transaction_user` | Database username |
| `QUARKUS_DATASOURCE_PASSWORD` | `transaction_pass` | Database password |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker |
| `QUARKUS_REST_CLIENT_ACCOUNT_SERVICE_URL` | `http://localhost:8081` | Account service URL |

### JWT Keys

The service uses RSA asymmetric keys for JWT authentication. **All microservices must share the same public/private key pair** for cross-service JWT validation.

To generate a new key pair:
```bash
openssl genrsa -out rsa_key.pem 2048
openssl pkcs8 -topk8 -nocrypt -in rsa_key.pem -out privateKey.pem
openssl rsa -in rsa_key.pem -pubout -out publicKey.pem
```

Copy the generated keys to `src/main/resources/` in all microservices.

---

## API Endpoints

Base URL: `http://localhost:8082/v1`

### Transaction Management

| Method | Endpoint | Role | Description |
|--------|----------|------|-------------|
| `GET` | `/transactions` | USER, ADMIN | List all transactions (paginated) |
| `POST` | `/transactions` | ADMIN | Create generic transaction |
| `GET` | `/transactions/{id}` | USER, ADMIN | Get transaction by ID |
| `GET` | `/transactions/{id}/status` | USER, ADMIN | Get transaction status |
| `POST` | `/transactions/{id}/cancel` | USER, ADMIN | Cancel pending transaction |
| `POST` | `/transactions/{id}/reverse` | ADMIN | Reverse completed transaction |

### Transfer Operations

| Method | Endpoint | Role | Description |
|--------|----------|------|-------------|
| `POST` | `/transactions/transfers` | USER, ADMIN | Execute money transfer |
| `POST` | `/transactions/transfers/validate` | USER, ADMIN | Validate transfer (dry-run) |
| `POST` | `/transactions/deposits` | USER, ADMIN | Execute deposit |
| `POST` | `/transactions/withdrawals` | USER, ADMIN | Execute withdrawal |

### Transaction History

| Method | Endpoint | Role | Description |
|--------|----------|------|-------------|
| `GET` | `/transactions/history/account/{accountNumber}` | USER, ADMIN | History by account |
| `GET` | `/transactions/history/customer/{customerId}` | USER, ADMIN | History by customer |

### Reports

| Method | Endpoint | Role | Description |
|--------|----------|------|-------------|
| `GET` | `/transactions/reports/summary` | USER, ADMIN | Summary statistics |
| `GET` | `/transactions/reports/daily` | USER, ADMIN | Daily breakdown |

### Observability

| Endpoint | Description |
|----------|-------------|
| `GET /q/health` | Full health check |
| `GET /q/health/live` | Liveness probe |
| `GET /q/health/ready` | Readiness probe (includes DB check) |
| `GET /q/metrics` | Prometheus metrics |

---

## Usage Examples

### 1. Obtain JWT Token

First, generate a JWT token using the private key (or use a test token generator):

```bash
# Using SmallRye JWT CLI or your JWT tool
# Token payload example:
{
  "sub": "user@challengebank.com",
  "iss": "https://challengebank.com",
  "groups": ["ROLE_USER"],
  "exp": 1800000000
}
```

### 2. Execute a Transfer

```bash
curl -X POST http://localhost:8082/v1/transactions/transfers \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "sourceAccountNumber": "1234567890123456",
    "destinationAccountNumber": "9876543210987654",
    "amount": 1500.00,
    "currency": "USD",
    "description": "Payment for invoice #12345",
    "referenceNumber": "INV-12345"
  }'
```

**Response:**
```json
{
  "transactionId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
  "transactionType": "TRANSFER",
  "sourceAccountNumber": "1234567890123456",
  "destinationAccountNumber": "9876543210987654",
  "amount": 1500.00,
  "currency": "USD",
  "fee": 3.75,
  "totalAmount": 1503.75,
  "status": "COMPLETED",
  "description": "Payment for invoice #12345",
  "referenceNumber": "INV-12345",
  "initiatedBy": "user@challengebank.com",
  "createdAt": "2024-01-25T14:30:00",
  "processedAt": "2024-01-25T14:30:01",
  "completedAt": "2024-01-25T14:30:02"
}
```

### 3. Validate a Transfer (Dry-Run)

```bash
curl -X POST http://localhost:8082/v1/transactions/transfers/validate \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "sourceAccountNumber": "1234567890123456",
    "destinationAccountNumber": "9876543210987654",
    "amount": 1500.00
  }'
```

**Response:**
```json
{
  "valid": true,
  "sourceAccountNumber": "1234567890123456",
  "destinationAccountNumber": "9876543210987654",
  "amount": 1500.00,
  "estimatedFee": 3.75,
  "totalAmount": 1503.75,
  "availableBalance": 15250.50,
  "validationErrors": [],
  "message": "Transfer can be processed successfully"
}
```

### 4. Execute a Deposit

```bash
curl -X POST http://localhost:8082/v1/transactions/deposits \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "1234567890123456",
    "amount": 1000.00,
    "currency": "USD",
    "description": "ATM deposit at Main Branch",
    "depositMethod": "ATM"
  }'
```

### 5. Execute a Withdrawal

```bash
curl -X POST http://localhost:8082/v1/transactions/withdrawals \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "accountNumber": "1234567890123456",
    "amount": 500.00,
    "currency": "USD",
    "description": "ATM withdrawal",
    "withdrawalMethod": "ATM"
  }'
```

### 6. Get Transaction Status

```bash
curl http://localhost:8082/v1/transactions/9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d/status \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

**Response:**
```json
{
  "transactionId": "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d",
  "status": "COMPLETED",
  "statusHistory": [
    {"status": "PENDING", "timestamp": "2024-01-25T14:30:00", "changedBy": "system"},
    {"status": "PROCESSING", "timestamp": "2024-01-25T14:30:01", "changedBy": "system"},
    {"status": "COMPLETED", "timestamp": "2024-01-25T14:30:02", "changedBy": "system"}
  ],
  "lastUpdated": "2024-01-25T14:30:02",
  "canBeReversed": true,
  "canBeCancelled": false
}
```

### 7. Reverse a Transaction (Admin Only)

```bash
curl -X POST http://localhost:8082/v1/transactions/9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d/reverse \
  -H "Authorization: Bearer <ADMIN_JWT_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "reason": "Customer request - erroneous transaction",
    "notes": "Approved by manager Jane Doe"
  }'
```

### 8. Get Transaction Summary Report

```bash
curl "http://localhost:8082/v1/transactions/reports/summary?startDate=2024-01-01T00:00:00&endDate=2024-01-31T23:59:59" \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

**Response:**
```json
{
  "startDate": "2024-01-01T00:00:00",
  "endDate": "2024-01-31T23:59:59",
  "totalTransactions": 1250,
  "totalAmount": 1500000.00,
  "totalFees": 3750.00,
  "byType": {
    "TRANSFER": {"count": 750, "totalAmount": 1125000.00, "averageAmount": 1500.00, "totalFees": 2812.50},
    "DEPOSIT": {"count": 350, "totalAmount": 280000.00, "averageAmount": 800.00, "totalFees": 0.00},
    "WITHDRAWAL": {"count": 150, "totalAmount": 95000.00, "averageAmount": 633.33, "totalFees": 0.00}
  },
  "byStatus": {
    "COMPLETED": 1100,
    "FAILED": 50,
    "PENDING": 75,
    "REVERSED": 25
  }
}
```

---

## Authentication & Authorization

### JWT Configuration

- **Issuer:** `https://challengebank.com`
- **Algorithm:** RS256 (RSA + SHA-256)
- **Key type:** RSA 2048-bit
- **Token location:** `Authorization: Bearer <token>` header

### Test Credentials

| User | Role | Description |
|------|------|-------------|
| `user@challengebank.com` | `ROLE_USER` | Standard user - can view transactions, execute transfers/deposits/withdrawals, cancel pending transactions |
| `admin@challengebank.com` | `ROLE_ADMIN` | Administrator - full access including reversals, generic transaction creation |

### Role Permissions

| Endpoint | ROLE_USER | ROLE_ADMIN |
|----------|-----------|------------|
| GET /transactions | ✅ | ✅ |
| POST /transactions | ❌ | ✅ |
| GET /transactions/{id} | ✅ | ✅ |
| GET /transactions/{id}/status | ✅ | ✅ |
| POST /transactions/{id}/cancel | ✅ | ✅ |
| POST /transactions/{id}/reverse | ❌ | ✅ |
| POST /transfers | ✅ | ✅ |
| POST /transfers/validate | ✅ | ✅ |
| POST /deposits | ✅ | ✅ |
| POST /withdrawals | ✅ | ✅ |
| GET /history/* | ✅ | ✅ |
| GET /reports/* | ✅ | ✅ |

### Generating Test JWT Tokens

```bash
# Generate tokens using SmallRye JWT CLI (included via quarkus-smallrye-jwt-build)
# Or use the TokenGenerator utility in your test setup

# Example token payload for ROLE_USER:
{
  "sub": "user@challengebank.com",
  "upn": "user@challengebank.com",
  "iss": "https://challengebank.com",
  "groups": ["ROLE_USER"],
  "iat": 1706194200,
  "exp": 1706197800
}

# Example token payload for ROLE_ADMIN:
{
  "sub": "admin@challengebank.com",
  "upn": "admin@challengebank.com",
  "iss": "https://challengebank.com",
  "groups": ["ROLE_USER", "ROLE_ADMIN"],
  "iat": 1706194200,
  "exp": 1706197800
}
```

---

## Kafka Integration

### Topics

| Topic | Producer | Consumer | Description |
|-------|----------|----------|-------------|
| `transactions.completed` | ms-transaction-service | ms-account-service | Published when transfer/deposit/withdrawal completes |
| `transactions.failed` | ms-transaction-service | ms-account-service | Published when transaction fails |

### Event Schema

```json
{
  "eventId": "uuid",
  "eventType": "TRANSACTION_COMPLETED | TRANSACTION_FAILED",
  "transactionId": "uuid",
  "transactionType": "TRANSFER | DEPOSIT | WITHDRAWAL | ...",
  "sourceAccountNumber": "1234567890123456",
  "destinationAccountNumber": "9876543210987654",
  "amount": 1500.00,
  "fee": 3.75,
  "totalAmount": 1503.75,
  "currency": "USD",
  "status": "COMPLETED | FAILED",
  "referenceNumber": "REF-001",
  "initiatedBy": "user@challengebank.com",
  "errorMessage": null,
  "timestamp": "2024-01-25T14:30:02"
}
```

### Account Service Kafka Consumer

The `ms-account-service` subscribes to both topics and logs structured audit entries:
- **On `TRANSACTION_COMPLETED`**: Logs successful transaction audit trail
- **On `TRANSACTION_FAILED`**: Logs failed transaction for monitoring and alerting

---

## Observability

### Health Checks

```bash
# Full health status
curl http://localhost:8082/q/health

# Liveness
curl http://localhost:8082/q/health/live

# Readiness (includes database connectivity)
curl http://localhost:8082/q/health/ready
```

### Custom Metrics (Prometheus Format)

Available at `GET /q/metrics`:

| Metric | Type | Description |
|--------|------|-------------|
| `transaction_transfer_success_total` | Counter | Total successful transfer operations |
| `transaction_transfer_failure_total` | Counter | Total failed transfer operations |
| `transaction_transfer_total_amount` | Gauge | Total amount processed |
| `transaction_completed_total` | Gauge | Current count of COMPLETED transactions |
| `transaction_failed_total` | Gauge | Current count of FAILED transactions |
| `transaction_pending_total` | Gauge | Current count of PENDING transactions |

### Distributed Tracing

All requests include a correlation ID for distributed tracing:
- **Request header:** `X-Correlation-Id` (auto-generated if not provided)
- **Response header:** `X-Correlation-Id` (echoed back)
- **Logs:** Correlation ID included in every structured log entry

```bash
# Pass custom correlation ID
curl http://localhost:8082/v1/transactions \
  -H "Authorization: Bearer <TOKEN>" \
  -H "X-Correlation-Id: my-trace-id-12345"
```

---

## Database Schema

```sql
transactions (
  transaction_id          UUID PRIMARY KEY,
  transaction_type        VARCHAR(15) NOT NULL,  -- TRANSFER, DEPOSIT, WITHDRAWAL, etc.
  source_account_number   VARCHAR(20),           -- NULL for deposits
  destination_account_number VARCHAR(20),        -- NULL for withdrawals
  amount                  DOUBLE PRECISION NOT NULL,
  currency                VARCHAR(3) NOT NULL DEFAULT 'USD',
  fee                     DOUBLE PRECISION NOT NULL DEFAULT 0,
  total_amount            DOUBLE PRECISION NOT NULL,
  status                  VARCHAR(15) NOT NULL,  -- PENDING, PROCESSING, COMPLETED, FAILED, REVERSED, CANCELLED
  description             VARCHAR(500),
  reference_number        VARCHAR(100),
  initiated_by            VARCHAR(255),          -- JWT subject who initiated
  deposit_method          VARCHAR(20),           -- CASH, CHECK, WIRE, ATM, MOBILE
  withdrawal_method       VARCHAR(20),           -- CASH, CHECK, WIRE, ATM, TRANSFER
  reversal_reason         VARCHAR(500),
  reversal_notes          VARCHAR(1000),
  error_message           VARCHAR(500),
  original_transaction_id UUID,                  -- For reversals - references original
  metadata                TEXT,                  -- JSON metadata (channel, IP, device)
  created_at              TIMESTAMP NOT NULL,
  processed_at            TIMESTAMP,
  completed_at            TIMESTAMP
)
```

---

## Transaction Fee Structure

| Transaction Type | Fee |
|-----------------|-----|
| TRANSFER | 0.25% of amount (configurable via `transaction.transfer.fee.rate`) |
| DEPOSIT | $0.00 (configurable via `transaction.deposit.fee.flat`) |
| WITHDRAWAL | $0.00 (configurable via `transaction.withdrawal.fee.flat`) |

---

## Running the Full Challenge Bank Stack

To run all three microservices together:

```bash
# Start infrastructure (all databases + Kafka)
cd ms-transaction-service
docker-compose up postgres zookeeper kafka -d

cd ../ms-customer-service
docker-compose up postgres -d

cd ../ms-account-service
docker-compose up postgres -d

# Start services (in separate terminals)
cd ms-customer-service && ./mvnw quarkus:dev   # :8080
cd ms-account-service && ./mvnw quarkus:dev    # :8081
cd ms-transaction-service && ./mvnw quarkus:dev # :8082
```

---

## Error Responses

All errors follow a consistent format:

```json
{
  "timestamp": "2024-01-25T14:30:00",
  "status": 409,
  "error": "Conflict",
  "message": "Insufficient funds. Available: 100.00, Required: 1503.75",
  "path": "/v1/transactions/transfers",
  "errors": []
}
```

| HTTP Status | Scenario |
|-------------|----------|
| 400 Bad Request | Validation errors, invalid data |
| 401 Unauthorized | Missing or invalid JWT token |
| 403 Forbidden | Insufficient role permissions |
| 404 Not Found | Transaction or account not found |
| 409 Conflict | Insufficient funds, business rule violation |
| 500 Internal Server Error | Unexpected server error |
