# Courier Platform

![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 4.1](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F)
![Apache Kafka 4.1](https://img.shields.io/badge/Apache%20Kafka-4.1-231F20)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169E1)
![Redis 7](https://img.shields.io/badge/Redis-7-DC382D)
![OpenTelemetry](https://img.shields.io/badge/OpenTelemetry-Jaeger-425CC7)

An event-driven microservices platform for on-demand delivery. An order travels from checkout to the customer's door through stock reservation, card authorization, courier dispatch and payment capture, coordinated by an **orchestrated saga over Kafka**.

The project focuses on the parts that are hard in production: keeping data consistent without distributed transactions, surviving at-least-once delivery, resolving races between timeouts and late replies, and keeping a high-volume location stream away from the relational database.

## Contents

- [Highlights](#highlights)
- [Architecture](#architecture)
- [Services](#services)
- [Messaging](#messaging)
- [Reliability](#reliability)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Walkthrough](#walkthrough)
- [Project layout](#project-layout)
- [Status and roadmap](#status-and-roadmap)

## Highlights

- **Orchestrated saga.** `order-service` owns the order's state machine. It sends commands, reacts to their outcomes and is the only place that decides whether an order continues or is cancelled. Pickup is the saga's pivot: steps before it can be compensated, steps after it are retried.
- **Transactional outbox as a Spring Boot starter.** The business change and the outgoing message commit in one local transaction. A relay claims rows with `FOR UPDATE SKIP LOCKED` and publishes them to Kafka. The message id is assigned when the row is written, so a re-send keeps the same id, and the W3C `traceparent` is stored with the row so a trace survives the asynchronous hop.
- **Explicit state transitions.** Aggregates return a sealed `TransitionResult` (`Applied`, `Idempotent`, `Stale`, `Conflict`), and services handle it with exhaustive pattern matching. A duplicate or late message becomes a logged no-op instead of a bug.
- **A timeout means "unknown", not "no".** If no courier is confirmed within five minutes, the order is cancelled and every step that *might* have happened is compensated (`ReleaseCourier`, `CancelPayment`, `ReleaseStock`). A late `CourierAssigned` is ignored.
- **The hot path stays out of Postgres.** Live courier positions (~600 writes/s at the target scale) go to Redis: a GEO index of available couriers plus a last-seen sorted set. A scheduled job evicts couriers that stop reporting.
- **Race-free resource claims.** Couriers are claimed with `SELECT … FOR UPDATE SKIP LOCKED`, so two concurrent assignments never get the same courier. All items of an order are reserved in one transaction under row locks, and no lock is held across a network call.
- **Authorize at checkout, capture at pickup.** Money is captured when the platform takes on its first irreversible cost. The bank gateway is called with idempotency keys, and a repeated command is answered from the stored payment.
- **Distributed tracing.** Micrometer Tracing with OpenTelemetry, exported over OTLP to Jaeger, across REST calls, Kafka listeners and the outbox relay.

## Architecture

```mermaid
flowchart LR
    customer([Customer app])
    courierApp([Courier app])

    subgraph platform[Courier Platform]
        order["order-service<br/>saga orchestrator"]
        inventory[inventory-service]
        payment[payment-service]
        courier[courier-service]
        delivery[delivery-service]
        notification["notification-service<br/>(planned)"]
    end

    kafka{{Apache Kafka}}
    redis[("Redis<br/>live locations")]

    customer -->|REST| order
    courierApp -->|"REST: go online, location"| courier
    courierApp -->|"REST: pickup, deliver"| delivery

    order <-->|commands / events| kafka
    inventory <-->|commands / events| kafka
    payment <-->|commands / events| kafka
    courier <-->|commands / events| kafka
    delivery <-->|commands / events| kafka
    kafka -.->|events| notification

    courier --- redis
```

- **Database per service.** Each service owns its schema (`order_db`, `inventory_db`, `payment_db`, `courier_db`, `delivery_db`) and no service reads another service's tables. Schemas are versioned with Flyway, and Hibernate only validates them.
- **Orchestration for the core flow, choreography for side effects.** The business steps are driven by `order-service`. Side effects such as notifications only listen to events, and the orchestrator does not know they exist.
- **Synchronous only when the caller needs the answer now:** placing an order, courier app actions, queries.
- **Ids are shared, details stay with their owner.** `order-service` stores the `courierId` it learns, while the courier's phone number and location stay in `courier-service`.

### Happy path

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer
    participant O as order-service
    participant I as inventory-service
    participant P as payment-service
    participant K as courier-service
    participant D as delivery-service
    actor R as Courier app

    C->>O: POST /orders
    O->>O: price the order, save PENDING
    O-->>C: 201 Created (orderId)
    O->>I: ReserveStock
    I-->>O: StockReserved
    O->>P: AuthorizePayment
    P-->>O: PaymentAuthorized
    O->>K: AssignCourier(pickup, dropoff)
    Note over O: courier wait deadline starts (5 min)
    K-->>O: CourierAssigned(courierId)
    O->>D: AssignDelivery(courierId, pickup, dropoff)
    D-->>O: DeliveryAssigned(deliveryId)
    R->>D: POST /deliveries/{id}/pickup
    D-->>O: PickedUp (pivot)
    O->>P: CapturePayment
    P-->>O: PaymentCaptured
    R->>D: POST /deliveries/{id}/deliver
    D-->>O: Delivered, order COMPLETED
    D-->>K: Delivered, courier AVAILABLE again
```

Every arrow between services is a Kafka message written through the outbox. The failure and cancellation flows (out of stock, declined card, no courier, customer cancellation before pickup) are specified with sequence diagrams in [`docs/architecture.md`](docs/architecture.md#4-flows).

### Order lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: POST /orders
    PENDING --> STOCK_RESERVED: StockReserved
    STOCK_RESERVED --> PAYMENT_AUTHORIZED: PaymentAuthorized
    PAYMENT_AUTHORIZED --> COURIER_ASSIGNED: CourierAssigned
    COURIER_ASSIGNED --> DELIVERY_ASSIGNED: DeliveryAssigned
    DELIVERY_ASSIGNED --> PICKED_UP: PickedUp
    PICKED_UP --> COMPLETED: Delivered
    PAYMENT_AUTHORIZED --> CANCELLING: courier wait expired
    CANCELLING --> CANCELLED: compensations confirmed
    PICKED_UP --> PAYMENT_DUE: PaymentCaptureFailed
    COMPLETED --> [*]
    CANCELLED --> [*]
```

`PICKED_UP` is the point of no return: from there on the order can no longer be cancelled, and a failed capture moves it to `PAYMENT_DUE` for an operations process instead of undoing the delivery.

## Services

| Service | Port | Responsibility | Storage | HTTP API |
|---|---|---|---|---|
| **order-service** | 8081 | Order lifecycle, saga orchestrator, in-process pricing, courier wait deadline | `order_db` | `POST /orders` |
| **inventory-service** | 8085 | Stock and per-order reservations | `inventory_db` | `POST /stocks/{productId}/restock` |
| **payment-service** | 8082 | Authorize, capture and cancel against a bank gateway | `payment_db` | none, Kafka only |
| **courier-service** | 8083 | Fleet, availability, live locations, courier assignment | `courier_db`, Redis | `POST /api/v1/courier`, `GET /api/v1/courier`, `POST /api/v1/courier/{id}/online`, `POST /api/v1/courier/{id}/location` |
| **delivery-service** | 8084 | Physical task: assigned, picked up, delivered | `delivery_db` | `GET /api/v1/deliveries/{id}`, `POST /api/v1/deliveries/{id}/pickup`, `POST /api/v1/deliveries/{id}/deliver` |
| **notification-service** | 8086 | Customer notifications from events | `notification_db` | planned |
| **tracking-service** | – | Tracking read model | – | planned |

Every service with an HTTP API serves an OpenAPI description at `/v3/api-docs`.

### Shared libraries

| Module | Purpose |
|---|---|
| `libs/events-contract` | The shared language: commands, events, the message envelope, topic names and the message type registry, all as immutable Java records |
| `libs/domain-common` | `TransitionResult`, the sealed result type returned by every aggregate transition |
| `libs/outbox` | Transactional outbox in three modules: `outbox-core` (framework-free), `outbox-spring-boot-autoconfigure` (JDBC adapter, Kafka publisher, relay scheduler, Flyway migration for `outbox_event`) and `outbox-spring-boot-starter` |
| `libs/observability` | Actuator, Prometheus metrics and OpenTelemetry wiring |

## Messaging

**Commands** are imperative (`AssignCourier`), go to exactly one owner and may be rejected. **Events** are past tense (`CourierAssigned`), immutable facts with any number of listeners. Every command has an event for each outcome, otherwise the sender can only wait for its timeout.

| Topic | Key | Content |
|---|---|---|
| `inventory.commands`, `payment.commands`, `courier.commands`, `delivery.commands` | `orderId` | Commands, grouped by the owning service |
| `inventory.events`, `payment.events`, `courier.events`, `delivery.events` | `orderId` | Events, grouped by the source service |

Kafka only guarantees order within one partition of one topic. Keying by `orderId` keeps the messages of one order in order inside each topic, so `courier-service` always reads `AssignCourier` before `ReleaseCourier`. There is no ordering across topics, which is one more reason the orchestrator, not the listeners, decides what happens next.

| Command | Owner | Success | Business failure |
|---|---|---|---|
| `ReserveStock` | inventory | `StockReserved` | `OutOfStock` |
| `ReleaseStock` | inventory | `StockReleased` | – (compensation) |
| `AuthorizePayment` | payment | `PaymentAuthorized` | `PaymentAuthorizationFailed` |
| `CapturePayment` | payment | `PaymentCaptured` | `PaymentCaptureFailed` |
| `CancelPayment` | payment | `PaymentCancelled` | `PaymentCancelRejected` |
| `AssignCourier` | courier | `CourierAssigned` | `NoCourierAvailable` |
| `ReleaseCourier` | courier | `CourierReleased` | – (compensation) |
| `AssignDelivery` | delivery | `DeliveryAssigned` | – |
| `CancelDelivery` | delivery | `DeliveryCancelled` | `DeliveryCancelRejected` (already picked up) |

Each message travels in an envelope whose headers carry `messageId`, `type`, `version`, `correlationId`, `source` and `occurredAt`. The trace context travels in the W3C `traceparent` Kafka header.

## Reliability

| Problem | Approach |
|---|---|
| A database write and a Kafka publish cannot be atomic (dual write) | Transactional outbox: the message is written to `outbox_event` in the same transaction as the business change, and a relay publishes it |
| Several relay instances polling the same table | Rows are claimed with `FOR UPDATE SKIP LOCKED`, so each row goes to one relay |
| Kafka delivers at least once | Transitions are idempotent: reaching a state that is already reached is `Idempotent`, an outdated message is `Stale` |
| A cancel and a "courier found" race | The order's state check, the new state and the next outbox row are written in one transaction, so the database applies one of them first and there is no third outcome |
| Two orders claim the same courier | `SELECT … FOR UPDATE SKIP LOCKED` on available couriers with a fresh location |
| No reply at all | The courier wait deadline treats silence as unknown and compensates everything that may have happened |
| Business failure versus technical failure | A declined card or an empty fleet is published as an event and the saga reacts. A database or Redis outage is not an event: publishing one would cancel orders that would have succeeded |

The reasoning behind each decision, the full message catalog and the open questions live in [`docs/architecture.md`](docs/architecture.md).

## Tech stack

| Area | Choice |
|---|---|
| Language and framework | Java 21, Spring Boot 4.1, Spring Kafka, Spring Data JPA |
| Messaging | Apache Kafka 4.1 (KRaft, no ZooKeeper) |
| Storage | PostgreSQL 17 with Flyway migrations, Redis 7 (GEO, sorted sets) |
| Observability | Micrometer, Prometheus, Grafana, OpenTelemetry, Jaeger |
| API documentation | springdoc-openapi, Swagger UI |
| Build | Maven multi-module |
| Local infrastructure | Docker Compose |
| Tests | JUnit 5, AssertJ |

## Getting started

### Prerequisites

- JDK 21
- Maven 3.9 or newer
- Docker with Compose v2
- `make` (optional, the targets are thin wrappers around `docker compose`)

### 1. Start the infrastructure

```bash
make up
# or: docker compose -f deploy/compose/docker-compose.yml up -d
```

| Component | Address | Notes |
|---|---|---|
| Kafka | `localhost:29092` | Single KRaft node |
| Kafka UI | http://localhost:8080 | Browse topics and messages |
| PostgreSQL | `localhost:5434` | User `courier_admin`, password `courier_secret`; one database per service is created on first start |
| Redis | `localhost:6379` | Live courier locations |
| Jaeger UI | http://localhost:16686 | Traces; OTLP endpoint on `localhost:4318` |
| Grafana | http://localhost:3000 | Dashboard of all services, no login needed |
| Prometheus | http://localhost:9090 | Metrics of the last 7 days; `/targets` shows which services it can read |
| Swagger UI | http://localhost:8089 | OpenAPI docs of the REST services |

| Target | Effect |
|---|---|
| `make up` | Start all containers in the background |
| `make down` | Stop the containers and keep the data |
| `make reset` | Delete all data and start from scratch (the database init script runs again) |
| `make ps` | Show running containers |
| `make logs s=kafka` | Follow the logs of one container, or all of them without `s` |

### 2. Build

```bash
mvn clean install -DskipTests
```

### 3. Run the services

Start each service in its own terminal, or from the IDE. Flyway creates the schemas on startup.

```bash
mvn -pl order-service spring-boot:run
mvn -pl inventory-service spring-boot:run
mvn -pl payment-service spring-boot:run
mvn -pl delivery-service spring-boot:run
mvn -pl courier-service spring-boot:run -Dspring-boot.run.profiles=simulator
```

The `simulator` profile registers a few couriers around Istanbul, brings them online and keeps moving them, so there is always someone to assign. Without the profile, the standalone simulator plays the courier phones over HTTP:

```bash
java tools/CourierSimulator.java 3 3 http://localhost:8083   # couriers, interval in seconds, base URL
```

### Configuration

| Property | Default | Meaning |
|---|---|---|
| `order.courier-wait` | `5m` | How long an order waits for a courier before it is cancelled |
| `outbox.relay.poll-interval-ms` | `1000` | Outbox relay polling interval |
| `courier.location.cleanup-interval-ms` | `2000` | How often silent couriers are evicted from the Redis indexes |
| `courier.simulator.count`, `courier.simulator.interval-ms` | `3`, `3000` | Simulated couriers and their update interval |
| `management.tracing.sampling.probability` | `1.0` | Trace every request (local development) |

## Walkthrough

**1. Seed a product.**

```bash
docker exec -it courier-postgres psql -U courier_admin -d inventory_db \
  -c "INSERT INTO stock (product_id, available) VALUES ('7b1f0c6e-2f4e-4c1a-9a57-3f1d2b8e9c01', 100);"
```

**2. Place an order** (with `courier-service` running under the `simulator` profile):

```bash
curl -s -X POST http://localhost:8081/orders \
  -H 'Content-Type: application/json' \
  -d '{
        "customerId": "0f8fad5b-d9cb-469f-a165-70867728950e",
        "items":   [{ "productId": "7b1f0c6e-2f4e-4c1a-9a57-3f1d2b8e9c01", "quantity": 2 }],
        "pickup":  { "latitude": 41.0082, "longitude": 28.9784 },
        "dropoff": { "latitude": 41.0369, "longitude": 28.9850 }
      }'
```

**3. Watch the saga.** In Kafka UI, follow the order through `inventory.*`, `payment.*`, `courier.*` and `delivery.*`. In Jaeger, open a trace of `order-service` to see the whole chain across services.

**4. Act as the courier.** Take the `deliveryId` from the `DeliveryAssigned` event on `delivery.events`, then:

```bash
curl -X POST http://localhost:8084/api/v1/deliveries/<deliveryId>/pickup    # pivot: payment is captured
curl -X POST http://localhost:8084/api/v1/deliveries/<deliveryId>/deliver   # order completed, courier available
```

Both calls are idempotent: repeating one returns `200`, and an invalid transition (for example pickup after delivery) returns `409`.

## Project layout

```
.
├── order-service/              saga orchestrator, pricing, courier wait deadline
├── inventory-service/          stock and reservations
├── payment-service/            authorize and capture against a bank gateway (Kafka only)
├── courier-service/            fleet, live locations in Redis, assignment, simulator profile
├── delivery-service/           pickup and delivery task lifecycle
├── notification-service/       planned
├── tracking-service/           planned
├── libs/
│   ├── events-contract/        commands, events, envelope, topics
│   ├── domain-common/          TransitionResult
│   ├── outbox/                 transactional outbox: core, autoconfigure, starter
│   └── observability/          actuator and OpenTelemetry
├── deploy/compose/             local infrastructure
├── deploy/observability/       Prometheus targets, Grafana dashboard
├── docs/architecture.md        design document
└── tools/CourierSimulator.java standalone courier phone simulator
```

## Status and roadmap

| Capability | Status |
|---|---|
| Happy path from order to delivery, including capture at pickup | Done |
| Transactional outbox starter with `SKIP LOCKED` relay and trace propagation | Done |
| Idempotent state transitions with `TransitionResult` | Done |
| Live courier locations in Redis with silent-courier eviction | Done |
| Distributed tracing with OpenTelemetry and Jaeger | Done |
| Courier wait deadline | Partial: `order-service` cancels and sends the compensations, the receivers do not handle them yet |
| Failure paths (`OutOfStock`, `PaymentAuthorizationFailed`, `NoCourierAvailable`) | Partial: published by the owning services, the orchestrator's reaction is pending |
| Customer cancellation before pickup | Partial: `delivery-service` handles `CancelDelivery`, the order-side flow is pending |
| Idempotent consumers with a `processed_messages` table | Planned |
| Retry with backoff and dead-letter topics | Planned |
| Nearest-courier search with `GEOSEARCH` | Planned: the GEO index is maintained, assignment still picks the freshest available courier |
| `notification-service`, `tracking-service` | Planned |

The roadmap is tracked in [issue #21](https://github.com/emreekiziltoprak/courier-platform-microservices/issues/21). Authentication, an API gateway and multi-region support are out of scope for the first version.
