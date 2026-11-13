# ApexLedger: High-Throughput Event-Driven Banking & Ledger Platform

[![CI Pipeline](https://img.shields.io/badge/CI-Passing-10B981?style=for-the-badge&logo=githubactions&logoColor=white)](#)
[![Java 21 LTS](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#)
[![Spring Boot 3.3.4](https://img.shields.io/badge/Spring%20Boot-3.3.4-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](#)
[![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-KRaft-231F20?style=for-the-badge&logo=apachekafka&logoColor=white)](#)
[![Redis 7](https://img.shields.io/badge/Redis-7%20Redisson-DC382D?style=for-the-badge&logo=redis&logoColor=white)](#)
[![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16%20ACID-4169E1?style=for-the-badge&logo=postgresql&logoColor=white)](#)
[![React 18 TypeScript](https://img.shields.io/badge/React-18%20TS-61DAFB?style=for-the-badge&logo=react&logoColor=black)](#)

> **ApexLedger** is an enterprise-grade, high-frequency distributed financial engine and double-entry transaction ledger engineered for sub-5ms settlement latency, mathematical zero-sum guarantees, multi-layer concurrency fencing, and cryptographic tamper-evident audit trails.

---

## 1. Executive Summary: The Core Financial Problems

Traditional banking systems and naive microservice architectures suffer from catastrophic failure modes under high concurrency:

| Problem Domain                    | Naive Implementation Failure Mode                                                                                                                  | ApexLedger Production Solution                                                                                                                                                                                                         |
| :-------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------- | :------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| **Data Consistency**              | Direct database updates with loose CRUD balance mutations (`UPDATE accounts SET balance = balance + 100`).                                         | **Strict Double-Entry Bookkeeping**: Every transaction persists paired debit and credit journal entries satisfying $\sum \text{Debits} - \sum \text{Credits} = 0.0000$.                                                                |
| **Dual-Write Anomalies**          | Writing to the database and immediately publishing to Kafka in separate uncoordinated calls leads to ghost payments if Kafka fails.                | **Transactional Outbox Pattern**: Ledger entries and outbox events are committed in the _same local ACID transaction_. A dedicated polling worker dispatches events with exponential backoff.                                          |
| **Kafka Duplicates**              | At-least-once message delivery in Kafka results in duplicate crediting when consumer rebalances occur.                                             | **Transactional Inbox Pattern**: Consumers record message UUIDs in an `inbox_events` table within an ACID transaction, enforcing deterministic exactly-once processing semantics.                                                      |
| **Concurrency & Race Conditions** | Standard optimistic locking throws exceptions under concurrent withdrawal bursts; standalone Redis locks fail during JVM stop-the-world GC pauses. | **Multi-Layer Defense-in-Depth Fencing**: Edge Redisson distributed locks with deterministic UUID sorting + PostgreSQL pessimistic row locks (`SELECT FOR UPDATE`) + DB check constraints (`CHECK (balance - reserved_balance >= 0)`). |
| **Audit Ledger Tampering**        | Database records can be modified by rogue DBAs or compromised services without detection.                                                          | **Cryptographic SHA-256 Running Hash Chain**: Each ledger entry incorporates the cryptographic hash of the immediate prior entry, forming an immutable chained Merkle sequence verifiable on demand.                                   |

---

## 2. System Architecture

```mermaid
flowchart TD
    subgraph Client ["Client Layer"]
        UI["React 18 + TS Financial Dashboard"]
    end

    subgraph Edge ["Edge Gateway Layer (:8080)"]
        GW["Spring Cloud API Gateway"]
        AuthFilter["Reactive JWT Auth Filter"]
        CORS["CORS & Distributed Tracing Injector"]
    end

    subgraph Services ["Core Microservices"]
        AuthService["Account & Auth Service (:8081)<br/>Spring Security, BCrypt, JWT"]
        LedgerService["Ledger & Transaction Engine (:8082)<br/>Redisson, Pessimistic Row Lock, Double-Entry"]
        NotifService["Notification & Audit Service (:8083)<br/>Transactional Inbox, STOMP WebSockets"]
    end

    subgraph State ["Distributed State & Messaging"]
        PostgresAuth[("PostgreSQL: banking_auth")]
        PostgresLedger[("PostgreSQL: banking_ledger<br/>Accounts, Transfers, Journals, Outbox")]
        PostgresAudit[("PostgreSQL: banking_audit<br/>Inbox Events, Audit Logs")]
        RedisCache[("Redis 7: Distributed Locks & Idempotency")]
        KafkaCluster{{"Apache Kafka: banking.transfers.v1"}}
    end

    subgraph Observability ["Telemetry & Monitoring"]
        Prometheus["Prometheus (:9090)"]
        Grafana["Grafana Dashboard (:3001)"]
    end

    UI -->|"HTTP REST & STOMP /ws"| GW
    GW --> AuthFilter --> CORS
    CORS -->|"Route /api/v1/auth"| AuthService
    CORS -->|"Route /api/v1/accounts, /transfers, /ledger"| LedgerService
    CORS -->|"Route /api/v1/notifications, /ws"| NotifService

    AuthService --> PostgresAuth
    LedgerService --> RedisCache
    LedgerService --> PostgresLedger
    LedgerService -->|"Transactional Outbox Publisher"| KafkaCluster
    KafkaCluster -->|"Consumer with Transactional Inbox"| NotifService
    NotifService --> PostgresAudit
    NotifService -->|"WebSocket Push (/topic/transactions)"| UI

    LedgerService -.->|"Metrics (/actuator/prometheus)"| Prometheus
    NotifService -.->|"Metrics (/actuator/prometheus)"| Prometheus
    AuthService -.->|"Metrics (/actuator/prometheus)"| Prometheus
    GW -.->|"Metrics (/actuator/prometheus)"| Prometheus
    Prometheus --> Grafana
```

---

## 3. Core Mathematical & Engineering Invariants

### A. Strict Double-Entry Ledger Bookkeeping

Every transaction is posted as an immutable `JournalEntryEntity` comprising two or more `LedgerEntryEntity` records:
$$\Delta \text{Balance} = \sum_{i=1}^{n} \text{Amount}_i \cdot \text{Sign}(\text{Direction}_i) = 0.0000$$

- Accounts maintain four-decimal precision (`DECIMAL(19,4)`), eliminating floating-point rounding errors.
- Monotonic balance increments and decrements are recorded in an append-only ledger.

### B. Multi-Layer Concurrency Fencing

To prevent balance overdrafts and deadlocks under concurrent load:

1. **Redisson Distributed Locks**: The system acquires locks in lexicographical order by account UUID, mathematically eliminating circular wait conditions (deadlock prevention).
2. **PostgreSQL Pessimistic Row Locking**: Within the database transaction, accounts are locked via `SELECT ... FOR UPDATE` ordered deterministically by ID.
3. **Database Check Constraints**: Enforced at the engine level:
   ```sql
   ALTER TABLE accounts ADD CONSTRAINT chk_accounts_balance_non_negative
       CHECK (balance - reserved_balance >= 0);
   ```

### C. Cryptographic SHA-256 Running Hash Chain

Every ledger entry computes an immutable running hash based on its predecessor:
$$H_n = \text{SHA-256}\Big(H_{n-1} \,\|\, \text{EntryID} \,\|\, \text{AccountID} \,\|\, \text{Direction} \,\|\, \text{Amount} \,\|\, \text{RunningBalance} \,\|\, \text{Timestamp}\Big)$$
Any unauthorized modification of historical rows causes instant hash divergence, detected by the on-demand integrity audit endpoint (`GET /api/v1/ledger/verify-integrity`).

---

## 4. Quick Start in 3 Commands

### Prerequisites

- Docker & Docker Compose v2+
- (Optional for local development): Java 21 LTS, Node.js 20+, Maven 3.9+

### 1. Build Backend Microservices & Frontend

```bash
# Build all backend Java microservices into JAR artifacts
mvn clean package -DskipTests

# Build React TypeScript production assets
cd frontend/dashboard && npm install && npm run build && cd ../..
```

### 2. Launch Full Microservices Ecosystem

```bash
docker compose up --build -d
```

### 3. Verify System Health

Open your browser to the services:

- **Financial Dashboard**: [http://localhost:3000](http://localhost:3000)
- **API Gateway**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- **Prometheus Metrics**: [http://localhost:9090](http://localhost:9090)
- **Grafana Observability**: [http://localhost:3001](http://localhost:3001) _(Credentials: `admin` / `admin`)_

---

## 5. Pre-Seeded Demonstration Accounts

The platform seeds realistic financial accounts and authenticated users via Flyway migrations:

### Authenticated Personas (`password123`)

- `alice` (Role: `ROLE_USER`)
- `bob` (Role: `ROLE_MERCHANT`)
- `auditor` (Role: `ROLE_AUDITOR`)

### Seed Financial Accounts

| Account Holder       | Account Number | Type        | Currency | Initial Balance |
| :------------------- | :------------- | :---------- | :------- | :-------------- |
| Alice Checking       | `ACC-10001`    | `ASSET`     | `USD`    | $10,000.00      |
| Bob Merchant Reserve | `ACC-10002`    | `LIABILITY` | `USD`    | $50,000.00      |
| Operational Vault    | `ACC-10003`    | `ASSET`     | `USD`    | $250,000.00     |

---

## 6. API Reference & Contract Examples

### 1. Execute Double-Entry Transfer

```http
POST /api/v1/transfers HTTP/1.1
Host: localhost:8080
Authorization: Bearer <JWT_TOKEN>
Content-Type: application/json
Idempotency-Key: a4c89140-5e36-4d57-897b-99f6b9576b25

{
  "sourceAccountId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
  "destinationAccountId": "b2c3d4e5-f6a7-8b9c-0d1e-2f3a4b5c6d7e",
  "amount": 250.00,
  "currency": "USD",
  "description": "Invoice #4810 Settlement"
}
```

#### Successful Settlement Response (`200 OK`)

```json
{
  "success": true,
  "message": "Transfer processed successfully",
  "data": {
    "transferId": "0d94726e-44db-4b67-89ef-ef36881c1432",
    "status": "SETTLED",
    "sourceAccountId": "a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d",
    "destinationAccountId": "b2c3d4e5-f6a7-8b9c-0d1e-2f3a4b5c6d7e",
    "amount": 250.0,
    "currency": "USD",
    "createdAt": "2026-11-13T17:00:00.120Z",
    "settledAt": "2026-11-13T17:00:00.125Z"
  },
  "timestamp": "2026-11-13T17:00:00.126Z"
}
```

### 2. Verify Cryptographic Ledger Integrity

```http
GET /api/v1/ledger/verify-integrity HTTP/1.1
Host: localhost:8080
Authorization: Bearer <JWT_TOKEN>
```

```json
{
  "success": true,
  "data": {
    "intact": true,
    "totalEntriesChecked": 4,
    "latestLedgerHash": "9b64c05ef1ad793be589c37554cb659c049d5c3aa8cf0696bf5e5c3e60e81c12",
    "verifiedAt": "2026-11-13T17:01:00.000Z"
  }
}
```

---

## 7. Real-Time STOMP WebSocket Protocol

The React client establishes a persistent connection over SockJS to `/ws`:

- **Broker Prefix**: `/topic`
- **Global Transaction Feed**: `/topic/transactions`
- **Account-Specific Stream**: `/topic/accounts/{accountId}/transactions`

When a transfer is committed, the Transactional Outbox worker publishes a `TransferSettledEvent` to Kafka. The Notification Service consumes the event idempotently via its Transactional Inbox and broadcasts a STOMP receipt to the React UI, automatically refreshing TanStack Query balance caches without manual page reloads.

---

## 8. Troubleshooting Playbook

| Symptom                                           | Probable Cause                                        | Remediation                                                                                                                                                        |
| :------------------------------------------------ | :---------------------------------------------------- | :----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `RedisConnectionException` in standalone test run | Redis daemon is not running on `localhost:6379`.      | `RedissonDistributedLockService` features an automatic resilient fallback to local in-memory reentrant locks if Redis is unreachable during isolated unit testing. |
| `chk_accounts_balance_non_negative` violation     | Overdraft attempted beyond account available balance. | Expected behavior. Verify source balance before issuing transfer; client receives HTTP 400 with descriptive error detail.                                          |
| Kafka `GroupCoordinatorNotAvailableException`     | KRaft broker is initializing consensus.               | Allow 5-10 seconds for initial cluster quorum formation. The services include retry backoff policies.                                                              |

---

## 9. Production Observability & SLO Matrix

| Operational Metric | Target SLO | Monitoring Probe / Query |
| :--- | :--- | :--- |
| **Transfer Settlement Latency (P99)** | `< 5.0ms` | `histogram_quantile(0.99, sum(rate(http_server_requests_seconds_bucket{uri="/api/v1/transfers"}[1m])) by (le))` |
| **Ledger Invariant Zero-Sum Divergence** | `0.0000` (Strict 0) | `GET /api/v1/ledger/verify-integrity` (returns `intact: true`) |
| **Transactional Outbox Lag** | `< 500ms` | `SELECT COUNT(*) FROM outbox_events WHERE status = 'PENDING' AND created_at < NOW() - INTERVAL '5 seconds'` |
| **Transactional Inbox Duplicate Defense** | `100% deduplicated` | Handled via PostgreSQL unique index on `inbox_events.event_id` |
| **HikariCP Connection Pool Exhaustion** | `< 80% active` | `hikaricp_connections_active{app="ledger-service"}` |

