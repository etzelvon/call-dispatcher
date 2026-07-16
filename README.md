# 📞 Call Dispatcher Simulation

> **Inbound Call Dispatcher Simulation**
> Java 17 · Spring Boot 3.5 · H2 Database · 48 Tests · REST API + Web Dashboard

---

## ⚡ Quick Start

```bash
# Tek komutla çalıştır (H2 in-memory)
mvn spring-boot:run

# Testleri çalıştır
mvn test
```

| Servis | URL |
|---|---|
| Web Dashboard | http://localhost:8080 |
| API Base | http://localhost:8080/api |
| H2 Console | http://localhost:8080/h2-console |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Health Check | http://localhost:8080/actuator/health |

> H2 Console: JDBC URL = `jdbc:h2:mem:calldispatcher`, User = `sa`, Password = *(boş)*

---

## 🔄 Sistem Mimarisi

### Call Lifecycle (State Machine)

```mermaid
stateDiagram-v2
    [*] --> WAITING : Call Created
    WAITING --> ASSIGNED : Agent Available (FIFO)
    ASSIGNED --> COMPLETED : Processing Done (3-5s)
    COMPLETED --> [*]

    note right of ASSIGNED
        Agent becomes BUSY
        Idempotency guard prevents
        double-completion
    end note
```

### Agent Status Transitions

```mermaid
stateDiagram-v2
    [*] --> AVAILABLE : Agent Created
    AVAILABLE --> BUSY : Call Assigned
    BUSY --> AVAILABLE : Call Completed (auto)
    AVAILABLE --> OFFLINE : Manual Pause
    OFFLINE --> AVAILABLE : Manual Resume

    note right of BUSY
        ❌ BUSY → OFFLINE (blocked)
        ❌ BUSY → AVAILABLE (manual blocked)
        Only CallSimulator can release BUSY
    end note
```

### Dispatch Flow (Event-Driven)

```mermaid
sequenceDiagram
    participant API as REST API
    participant CS as CallService
    participant EP as EventPublisher
    participant L as Listener
    participant DS as DispatchService
    participant SIM as CallSimulator

    API->>CS: POST /api/calls
    CS->>EP: CALL_CREATED event
    EP->>L: onAssignmentEvent()
    L->>DS: dispatch()

    DS->>DS: tryLock() (fair ReentrantLock)
    DS->>DS: Find oldest WAITING call (FIFO)
    DS->>DS: Find oldest AVAILABLE agent
    DS->>CS: call.setStatus(ASSIGNED)
    DS->>SIM: simulateCallProcessing()

    Note over SIM: ScheduledExecutorService<br/>3-5s random delay (non-blocking)

    SIM->>CS: call.setStatus(COMPLETED)
    SIM->>EP: CALL_COMPLETED event
    EP->>L: onAssignmentEvent()
    L->>DS: dispatch() ⟳ next call
```

### Layered Architecture

```mermaid
graph TD
    subgraph "Presentation Layer"
        CTRL[Controllers]
        DTO[DTOs / Records]
    end

    subgraph "Business Layer"
        AS[AgentService]
        CS[CallService]
        DS[DispatchService]
        SIM[CallSimulator]
    end

    subgraph "Event Bus"
        EVT[AssignmentEvent]
        LSN[EventListener]
    end

    subgraph "Data Layer"
        REPO[Spring Data JPA Repositories]
        DB[(H2 In-Memory DB)]
    end

    subgraph "Domain Layer"
        M[Model Entities]
        ENM[Enums]
        EXC[Domain Exceptions]
    end

    CTRL --> AS
    CTRL --> CS
    CTRL --> DTO
    AS --> EVT
    CS --> EVT
    SIM --> EVT
    EVT --> LSN
    LSN --> DS
    DS --> SIM
    AS --> REPO
    CS --> REPO
    DS --> REPO
    SIM --> AS
    REPO --> DB
    REPO --> M
    AS --> ENM
    CS --> ENM
```

---

## 📡 API Endpoints

### Agent Management

| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/agents` | Create new agent | 201, 400 |
| `DELETE` | `/api/agents/{id}` | Remove agent (not BUSY) | 204, 404, 409 |
| `PATCH` | `/api/agents/{id}/status` | Change agent status | 200, 400, 404 |
| `GET` | `/api/agents` | List all agents | 200 |
| `GET` | `/api/agents?status=AVAILABLE` | Filter by status | 200 |
| `GET` | `/api/agents/{id}` | Get single agent | 200, 404 |

### Call Management

| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/calls` | Create new call | 201, 400 |
| `POST` | `/api/calls/import` | CSV bulk import | 200 |
| `GET` | `/api/calls` | List all calls | 200 |
| `GET` | `/api/calls/{id}` | Get single call | 200, 404 |
| `GET` | `/api/calls/waiting` | Waiting queue | 200 |
| `GET` | `/api/calls/active` | Active (ASSIGNED) | 200 |
| `GET` | `/api/calls/completed` | Completed calls | 200 |
| `GET` | `/api/calls/completed/csv` | Export as CSV | 200 |

### System Monitoring

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/monitor` | Full system status snapshot |

**Example: /api/monitor response**
```json
{
  "totalCalls": 42,
  "waitingCalls": 3,
  "activeCalls": 5,
  "completedCalls": 34,
  "availableAgents": 2,
  "busyAgents": 5,
  "offlineAgents": 1,
  "totalAgents": 8,
  "timestamp": "2026-07-14T20:00:00Z"
}
```

---

## 🧪 curl Test Suite

```bash
# ── System Status ──────────────────────────
curl http://localhost:8080/api/monitor | jq

# ── Create Call ────────────────────────────
curl -X POST http://localhost:8080/api/calls \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"Ahmet Yılmaz","phoneNumber":"555-1234"}'

# ── Wait 3-5 seconds, then check ────────────
curl http://localhost:8080/api/monitor | jq

# ── List Agents ────────────────────────────
curl http://localhost:8080/api/agents | jq

# ── Add Agent ──────────────────────────────
curl -X POST http://localhost:8080/api/agents \
  -H 'Content-Type: application/json' \
  -d '{"name":"Agent-6"}'

# ── Set Agent Offline ──────────────────────
curl -X PATCH http://localhost:8080/api/agents/{id}/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"OFFLINE"}'

# ── CSV Import ─────────────────────────────
echo "CustomerName,PhoneNumber" > calls.csv
echo "Ali Veli,555-1111111" >> calls.csv
echo "Ayşe Demir,555-2222222" >> calls.csv
curl -X POST -F "file=@calls.csv" http://localhost:8080/api/calls/import

# ── CSV Export ─────────────────────────────
curl http://localhost:8080/api/calls/completed/csv

# ── Validation Error Test ──────────────────
curl -X POST http://localhost:8080/api/calls \
  -H 'Content-Type: application/json' \
  -d '{"customerName":"","phoneNumber":"abc"}'
# → 400: "customerName: must not be blank; phoneNumber: must be 7-20 digits"

# ── 404 Test ───────────────────────────────
curl http://localhost:8080/api/agents/nonexistent
# → 404: "Agent not found with id: nonexistent"
```

---

## 📁 Project Structure

```
src/main/java/com/calldispatcher/
├── CallDispatcherApplication.java   # @SpringBootApplication + @EnableScheduling
├── config/
│   ├── SimulationProperties.java    # @ConfigurationProperties → application.yml
│   ├── DispatcherConfig.java        # ScheduledExecutorService bean + @PreDestroy
│   └── AppBootstrap.java            # CommandLineRunner: 5 initial agents
├── model/
│   ├── Agent.java                   # @Entity → H2 table 'agents'
│   ├── AgentStatus.java             # enum: AVAILABLE, BUSY, OFFLINE
│   ├── Call.java                    # @Entity → H2 table 'calls'
│   └── CallStatus.java              # enum: WAITING, ASSIGNED, COMPLETED
├── dto/
│   ├── request/                     # API contracts (records)
│   │   ├── CreateAgentRequest.java
│   │   ├── CreateCallRequest.java
│   │   ├── UpdateAgentStatusRequest.java
│   │   └── ImportCallCsvRequest.java
│   └── response/                    # API contracts (records)
│       ├── AgentResponse.java
│       ├── CallResponse.java
│       ├── SystemStatusResponse.java
│       ├── ErrorResponse.java
│       └── ImportResultResponse.java
├── repository/
│   ├── AgentRepository.java         # Spring Data JPA interface
│   └── CallRepository.java          # Spring Data JPA interface
├── service/
│   ├── AgentService.java            # CRUD + status validation + releaseAgent
│   ├── CallService.java             # CRUD + event publishing
│   ├── DispatchService.java         # Auto-assignment engine (ReentrantLock)
│   └── CallSimulator.java           # Async call processing simulator
├── dispatcher/
│   ├── AssignmentEvent.java         # Domain event (CALL_CREATED/AGENT_AVAILABLE/CALL_COMPLETED)
│   └── AssignmentEventListener.java # Event-driven dispatch trigger
├── controller/
│   ├── AgentController.java         # /api/agents/**
│   ├── CallController.java          # /api/calls/** (CRUD + CSV import/export)
│   └── MonitorController.java       # /api/monitor
└── exception/
    ├── GlobalExceptionHandler.java  # @RestControllerAdvice → HTTP error mapping
    ├── AgentNotFoundException.java  # → 404
    ├── CallNotFoundException.java   # → 404
    ├── AgentIsBusyException.java    # → 409 Conflict
    └── InvalidStatusTransitionException.java # → 400 Bad Request

src/test/java/com/calldispatcher/
├── config/
│   └── SimulationPropertiesTest.java    # 7 property validation tests
├── controller/
│   ├── AgentControllerTest.java         # 6 API layer tests
│   ├── CallControllerTest.java          # 7 API layer tests (incl. CSV)
│   └── MonitorControllerTest.java       # 1 status endpoint test
├── integration/
│   └── FullDispatchFlowTest.java        # 3 full-stack integration tests
└── service/
    ├── AgentServiceTest.java            # 10 business logic tests
    ├── CallServiceTest.java             # 5 business logic tests
    ├── CallSimulatorTest.java           # 4 simulator tests
    └── DispatchServiceTest.java         # 5 dispatch algorithm tests
```

---

## 🧠 Design Decisions

### 1. Why This Project Structure?

| Decision | Rationale |
|---|---|
| **Layered Architecture** | Controller → Service → Repository. Each layer has a single responsibility. Changes to one layer (e.g., swapping in-memory for PostgreSQL) don't affect others. Testing is straightforward — mock the layer below, test the layer above. |
| **DTO Separation** | Request/Response objects (`record` types) are separate from domain entities. If the domain model gains internal fields (audit trails, internal IDs), the API contract stays stable. Java 17 `record` removes all getter/setter boilerplate. |
| **Interface-based Repository** | Started with `ConcurrentHashMap` in-memory, now uses Spring Data JPA with H2. The service layer never changed — only the implementation behind the interface. |
| **Event-Driven Dispatch** | `CallService`, `AgentService`, and `CallSimulator` don't call `DispatchService` directly. They publish domain events (`CALL_CREATED`, `AGENT_AVAILABLE`, `CALL_COMPLETED`). The `AssignmentEventListener` reacts and triggers dispatch. This eliminates circular dependencies and keeps services decoupled. |
| **@Scheduled Safety Net** | A belt-and-suspenders pattern. Even if an event is somehow dropped, the periodic `@Scheduled` dispatch (every 1s) catches any orphaned waiting calls. |
| **ReentrantLock over synchronized** | `tryLock()` lets threads return immediately instead of blocking — if another thread is already dispatching, it will process the entire queue anyway. `fair=true` prevents thread starvation. |
| **@Transactional Atomicity** | `DispatchService` and `CallSimulator.completeCall()` are `@Transactional`. call+agent state changes are atomic — if agent save fails, call assignment rolls back. Prevents orphaned ASSIGNED calls and permanently BUSY agents. |
| **@Version Optimistic Locking** | Agent and Call entities use `@Version` for optimistic concurrency control. REST API status changes and dispatch assignments are detected as conflicts (→ rollback) instead of silent last-write-wins. Pessimistic locking would be over-engineered at this scale. |
| **Spring Data JPA over raw JDBC** | H2 in-memory database requires zero setup (`mvn spring-boot:run` just works). No Docker, no PostgreSQL installation. `ddl-auto: create-drop` auto-creates tables from `@Entity` annotations. |

### 2. How Business Rules Are Modeled

**Domain-level validation, not service-level:**

```java
// Call.java — status transitions validated at the entity level
public void setStatus(CallStatus newStatus) {
    if (newStatus == null → throw InvalidStatusTransitionException
    if (this.status == COMPLETED  → throw   // Completed calls are immutable
    if (WAITING → COMPLETED       → throw   // Must go through ASSIGNED first
    if (ASSIGNED → WAITING        → throw   // No backwards transitions
}
```

This is a **Rich Domain Model** approach. No matter where `setStatus()` is called from (service, controller, test), the business rule always fires. No risk of forgetting validation. Uses domain-specific `InvalidStatusTransitionException` (→ HTTP 400) instead of generic `IllegalStateException` (→ HTTP 500).

**Idempotency in CallSimulator:**
```java
if (call.getStatus() != CallStatus.ASSIGNED) {
    return;  // Already completed or never assigned — skip silently
}
```

**FIFO Queue via `createdAt` ordering:**
```java
// Spring Data JPA derived query with secondary sort for determinism:
Optional<Call> findTopByStatusOrderByCreatedAtAscIdAsc(CallStatus status);
// → SELECT * FROM calls WHERE status = ? ORDER BY created_at ASC, id ASC LIMIT 1
//                                             ↑ secondary sort ensures deterministic FIFO
```

### 3. Assumptions

1. **UUID Primary Keys**: No sequential IDs. UUIDs prevent enumeration attacks and work naturally in distributed systems.
2. **Single JVM Instance**: No distributed locking needed. This is a simulation, not a production call center.
3. **BUSY Agent Cannot Be Deleted**: The agent must finish its current call (or be set OFFLINE, wait for completion, then deleted). This prevents orphaned calls.
4. **BUSY → OFFLINE Transition Blocked**: A busy agent going offline would leave its call in an undefined state.
5. **Empty Database = Bootstrap**: `AppBootstrap` creates 5 agents only if the agents table is empty — idempotent across restarts.
6. **CSV Import Skips Header Row**: Detects "customer" prefix in first line. Malformed rows are skipped and reported in the response.

---

## ⏳ What I Would Improve With More Time

These are features I would add if I had extra time. They are NOT in the current implementation but are documented here to show awareness of the product direction.

| # | Improvement | Why | Effort |
|---|---|---|---|
| 1 | **Round-Robin / Least-Recently-Used Dispatch** | Currently, it intentionally picks the oldest agent (`findTopByStatusOrderByCreatedAtAsc`) to keep the baseline dispatch logic deterministic. However, in a production environment with varying call durations, a "longest idle" strategy would be fairer. Requires adding a `lastAvailableAt` timestamp to Agent. | 1h |
| 2 | **Priority Queue for Calls** | VIP customers could skip the FIFO queue. Add a `priority` field to Call, sort by priority first, then `createdAt`. | 2h |
| 3 | **WebSocket Real-Time Dashboard** | The current dashboard polls every 2 seconds. WebSocket (`/ws/monitor`) would push state changes instantly, reducing unnecessary HTTP traffic. | 3h |
| 4 | **Call Duration Statistics** | Track average/min/max call duration per agent. Expose via `/api/monitor/stats`. Useful for workforce planning. | 2h |
| 5 | **Property-Based Testing** | Instead of hardcoded test values, use `jqwik` to test with random valid/invalid inputs. Example: "for any phone number with 7-20 digits, `createCall` should succeed." | 3h |
| 6 | **Stress Test** | `mvn test` creates 7 concurrent calls. A dedicated stress test with 1000 concurrent calls would verify thread safety under load. | 1h |
| 7 | **Docker Compose** | `docker-compose.yml` with the app + PostgreSQL (optional override). Makes it trivial for evaluators to run with `docker compose up`. | 1h |
| 8 | **Agent Skill Tags** | Agents could have skills (English, Technical, Billing). Calls could request specific skills. Dispatch would match skills before availability. | 4h |
| 9 | **Call Timeout / SLA Alert** | If a call stays WAITING for > 30 seconds, log a warning or publish an alert event. Simulation of real-world SLA monitoring. | 1h |
| 10 | **i18n Error Messages** | Error responses are hardcoded in English. Spring's `MessageSource` + `messages.properties` would support Turkish/English. | 2h |

**Why these are NOT implemented:** The assignment states "we value thoughtful design and clean implementation over the number of additional features." I chose depth over breadth — making the core dispatch engine thread-safe, event-driven, and fully tested rather than adding surface-level features.

---

## 🚀 Production Roadmap

If this were moving to production, here's what I would change and why:

| # | Change | Why |
|---|---|---|
| 1 | **H2 → PostgreSQL** | H2 is excellent for development but not for concurrent production workloads. PostgreSQL with connection pooling (HikariCP, already included in Spring Boot) handles real traffic. |
| 2 | **Flyway/Liquibase Migrations** | `ddl-auto: create-drop` destroys data on restart. Versioned migrations ensure schema changes are auditable and reversible. |
| 3 | **Redis Distributed Lock** | `ReentrantLock` only works within a single JVM. With multiple application instances behind a load balancer, Redis (`SETNX` + TTL) or PostgreSQL advisory locks prevent duplicate call assignments across instances. |
| 4 | **JWT Authentication** | Currently no auth. Spring Security + OAuth2/JWT with role-based access (admin vs operator). At minimum, an API key filter for machine-to-machine calls. |
| 5 | **Rate Limiting** | Bucket4j or Redis-backed rate limiter on `POST /api/calls` to prevent abuse. |
| 6 | **Structured Logging** | Logstash JSON format → ELK stack. Every call lifecycle event gets a `correlationId` for tracing across services. |
| 7 | **Micrometer + Prometheus** | Custom metrics: `call_waiting_duration_seconds`, `agent_utilization_ratio`, `dispatch_cycle_duration`. Grafana dashboard for real-time monitoring. |
| 8 | **Graceful Shutdown** | Already implemented (`@PreDestroy` on `ScheduledExecutorService`). In production, Kubernetes `terminationGracePeriodSeconds` should exceed the max call processing time. |
| 9 | **WebSocket Push** | Replace the dashboard's 2-second polling with WebSocket (`/ws/monitor`). `SimpMessagingTemplate` pushes state changes to connected clients in real time. |
| 10 | **Circuit Breaker** | If an external service is added (SMS notification, CRM integration), Resilience4j `@CircuitBreaker` prevents cascading failures. |
| 11 | **Docker + Compose** | Multi-stage Dockerfile. `docker-compose.yml` with app + PostgreSQL + Redis. Health checks on all containers. |
| 12 | **OpenAPI Contract Tests** | Springdoc already generates OpenAPI spec. Contract testing (Pact or Spring Cloud Contract) ensures API consumers don't break. |

---

## 🤖 AI Usage & Validation

This project was developed in partnership with an AI assistant using pair-programming.

### How AI Was Used

| Phase | AI Contribution | My Role |
|---|---|---|
| **Requirements Analysis** | Extracted functional and non-functional requirements from the assignment document | Validated against the original PDF; identified edge cases (idempotency, thread safety) |
| **Architecture Design** | Proposed layered architecture, event-driven dispatch, ReentrantLock strategy | Evaluated trade-offs; chose simplicity over patterns like Akka or Actor model for a junior-level assignment |
| **Code Generation** | Generated all layers: models, repositories, services, controllers, exceptions, DTOs, tests | Read every line; verified business rule implementation (auto-assign, FIFO, status transitions) |
| **Test Authoring** | Generated 48 tests covering unit, integration, and edge cases | Ran all tests; verified they exercise real business logic, not just mock happy paths |
| **Refactoring** | Migrated from in-memory `ConcurrentHashMap` to H2 + Spring Data JPA | Ensured zero service-layer changes; verified all 48 tests still pass |
| **Documentation** | Wrote this README, API docs, and Mermaid diagrams | Reviewed for accuracy; added production-specific rationale |

### How Suggestions Were Validated

1. **Compile-first**: Every suggestion was compiled and run — no speculative code accepted.
2. **Test-driven**: All 48 tests pass. Integration tests verify the full dispatch lifecycle (create → assign → complete → agent release).
3. **Business rule verification**: Manually traced the dispatch flow for edge cases (multiple concurrent calls, agent deletion during processing, double-completion attempts).
4. **Thread safety review**: Examined `ReentrantLock.tryLock()` semantics, `ConcurrentHashMap` atomicity, and `ScheduledExecutorService` lifecycle.

### Suggestions That Were Rejected

| Rejected | Reason |
|---|---|
| **`BlockingQueue` for call queue** | A `ConcurrentHashMap` + stream-based FIFO (via `createdAt` ordering) is simpler and sufficient. `BlockingQueue` adds complexity (producer-consumer pattern) without benefit for this use case. |
| **`@Async` for dispatch** | Spring's `@Async` proxy doesn't work for intra-class method calls. Extracting dispatch to a separate class would work, but the event-driven approach is cleaner and more testable. |
| **Actor Model / Akka** | Over-engineered for a junior-level take-home assignment. A single `ReentrantLock` provides the same correctness guarantees with a fraction of the complexity. |
| **Direct `DispatchService` call from `CallSimulator`** | Created a circular dependency (`DispatchService` → `CallSimulator` → `DispatchService`). Replaced with a `CALL_COMPLETED` domain event, fully eliminating `@Lazy` workarounds. |

---

## 📊 Test Coverage

```
Tests: 48 total, 0 failures
├── Unit Tests (38)
│   ├── AgentServiceTest      10 tests
│   ├── AgentControllerTest    6 tests
│   ├── CallServiceTest        5 tests
│   ├── CallControllerTest     7 tests
│   ├── CallSimulatorTest      4 tests
│   ├── DispatchServiceTest    5 tests
│   └── MonitorControllerTest  1 test
├── Property Validation (7)
│   └── SimulationPropertiesTest 7 tests
└── Integration (3)
    └── FullDispatchFlowTest   3 tests
        ├── applicationShouldStartWith5Agents
        ├── createCall_shouldAutoAssignAndComplete
        └── createMultipleCalls_shouldQueueAndProcess
```

---

## 🛠 Tech Stack

| Technology | Purpose |
|---|---|
| Java 17 | Language (records, `toList()`, `ThreadLocalRandom`) |
| Spring Boot 3.5.3 | Application framework |
| Spring Data JPA | Database abstraction |
| H2 Database | In-memory database (zero setup) |
| Tomcat (embedded) | HTTP server |
| SLF4J / Logback | Structured logging |
| JUnit 5 + Mockito | Testing |
| Awaitility | Async test assertions |
| SpringDoc OpenAPI | Swagger UI |
| Maven | Build & dependency management |
| Mermaid.js | Architecture diagrams |

