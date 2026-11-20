# Courier Platform – Architecture

> Status: living document. Decisions that are hard to reverse get an ADR in `docs/adr/`.

## 1. Scope

The first version covers one end-to-end flow:

1. A customer places an order (items from a store, pickup address, delivery address).
2. The price is calculated.
3. Stock is reserved.
4. The amount is blocked (authorized) on the customer's card.
5. The nearest available courier is assigned.
6. The courier picks the package up → **the payment is captured**.
7. The courier delivers the package → the customer is notified.

### Non-goals (for now)

- Live map tracking for the customer
- Customer cancellation after pickup, refunds after a failed delivery
- API gateway, authentication / authorization
- Tracking read model (`tracking-service`)
- Multiple cities / regions

### Assumptions (one large city)

| Metric | Value | Consequence |
|---|---|---|
| Peak orders | ~20 / s | ~200 Kafka messages / s, small for Kafka |
| Active couriers | ~3,000, location every ~5 s | **~600 location writes / s**: the real hot path, kept out of Postgres |

## 2. Services

| Service | Responsibility | Owns | Talks via |
|---|---|---|---|
| **order-service** | Order lifecycle, **saga orchestrator** | orders, order items, saga state | REST (in), commands (out), events (in/out) |
| **pricing** | Price quote | tariffs | Sync REST (inside order-service in the first version) |
| **inventory-service** | Stock and reservations | stock, reservations | Commands / events |
| **payment-service** | Authorize, capture, cancel | payments | Commands / events |
| **courier-service** | Fleet: availability, location, assignment | couriers; live locations in Redis | Commands / events, REST from courier app |
| **delivery-service** | Physical task: pickup → delivered | deliveries | REST from courier app, events |
| **notification-service** | Sends notifications, no business rules | sent notifications | Events (in) |

Each service owns its database. No service reads another service's tables.

## 3. Communication

- **Core flow → orchestration.** `order-service` drives the saga: it sends commands and reacts to their outcomes. One place knows where an order is.
- **Side effects → choreography.** Notification (and later tracking) only listen to events. `order-service` does not know they exist.
- **Sync only when the caller needs the answer now:** price quote, courier app actions, queries.
- **Commands** are imperative (`AssignCourier`), go to one owner and may be rejected. **Events** are past tense (`CourierAssigned`), immutable facts, any number of listeners.
- An event is never "sent to" a service. If we publish X so that Y does Z, it should be a command.

```mermaid
flowchart LR
    customer([Customer app]) -->|REST| order[order-service<br/>orchestrator]
    courierApp([Courier app]) -->|REST| delivery[delivery-service]
    courierApp -->|location| courier[courier-service]
    order -->|sync| pricing[pricing]
    order <-->|commands / events| kafka{{Kafka}}
    inventory[inventory-service] <--> kafka
    payment[payment-service] <--> kafka
    courier <--> kafka
    delivery <--> kafka
    kafka --> notification[notification-service]
    courier --- redis[(Redis GEO)]
```

## 4. Flows

### Happy path

```mermaid
sequenceDiagram
    autonumber
    actor C as Customer
    participant O as order-service
    participant I as inventory
    participant P as payment
    participant K as courier
    participant D as delivery
    actor R as Courier app
    participant N as notification

    C->>O: POST /orders (Idempotency-Key)
    O->>O: calculate price, save order PENDING
    O-->>C: orderId
    O->>I: ReserveStock
    I-->>O: StockReserved
    O->>P: AuthorizePayment
    P-->>O: PaymentAuthorized
    O->>K: AssignCourier
    K-->>O: CourierAssigned
    K-->>D: CourierAssigned (creates delivery task)
    R->>D: POST /deliveries/{id}/pickup
    D-->>O: PickedUp (pivot)
    O->>P: CapturePayment
    P-->>O: PaymentCaptured
    R->>D: POST /deliveries/{id}/deliver
    D-->>O: Delivered → order COMPLETED
    D-->>N: Delivered → notify customer
```

### Compensation: no courier available

```mermaid
sequenceDiagram
    participant O as order-service
    participant I as inventory
    participant P as payment
    participant K as courier

    O->>K: AssignCourier
    K-->>O: NoCourierAvailable
    par release money
        O->>P: CancelPayment
        P-->>O: PaymentCancelled
    and release stock
        O->>I: ReleaseStock
        I-->>O: StockReleased
    end
    O->>O: order CANCELLED, publish OrderCancelled
```

### Other failures

| Situation | Handling |
|---|---|
| `OutOfStock` | Order `CANCELLED` |
| `PaymentFailed` | `ReleaseStock` → order `CANCELLED` |
| `NoCourierAvailable` or saga timeout before pickup | `CancelPayment` + `ReleaseStock` → `CANCELLED` |
| Customer cancels after pickup | Rejected with `409`; `PickedUp` is the point of no return |
| Capture fails technically | Retry with backoff until it succeeds (steps after the pivot are retriable, not compensatable) |
| Capture fails for a business reason (card cancelled) | `PaymentCaptureFailed` → order `PAYMENT_DUE` → operations process (ask for another card, block new orders, alert) |

## 5. Message catalog

Every command gets an event for **each** outcome; otherwise the saga waits until its timeout.

| Command | Sender → owner | Success | Business failure |
|---|---|---|---|
| `ReserveStock` | order → inventory | `StockReserved` | `OutOfStock` |
| `ReleaseStock` | order → inventory | `StockReleased` | – (compensation: idempotent, retried until done) |
| `AuthorizePayment` | order → payment | `PaymentAuthorized` | `PaymentFailed(reason)` |
| `CancelPayment` | order → payment | `PaymentCancelled` | – (compensation) |
| `AssignCourier` | order → courier | `CourierAssigned` | `NoCourierAvailable` |
| `CapturePayment` | order → payment | `PaymentCaptured` | `PaymentCaptureFailed(reason)` |

Events without a command: `OrderCreated`, `OrderCompleted`, `OrderCancelled` (order), `PickedUp`, `Delivered` (delivery).

**No "negative" event for order creation.** A rejected `POST /orders` changes nothing, so it is a synchronous 4xx, not an event.

### Topics and keys

| Topic | Key | Content |
|---|---|---|
| `inventory.commands`, `payment.commands`, `courier.commands` | `orderId` | Commands, grouped by the owning service |
| `order.events`, `inventory.events`, `payment.events`, `courier.events`, `delivery.events` | `orderId` | Events, grouped by the source service |
| `courier.locations` | `courierId` | High-volume location updates |

Kafka orders messages only within a partition. Keying by `orderId` keeps every message of one order in order. One topic per *event type* would lose the order between, for example, `PaymentAuthorized` and `PaymentFailed`.

## 6. Key design decisions

### Price
- Fetched **synchronously** before the order is saved: a decision needs its data at decision time.
- The price is **never** taken from the client. Later the client sends a `quoteId`, and the server owns the price.

### Stock (inventory-service)
- Reserve with an **atomic conditional update**. The check and the write are one step, so there is no check-then-act race:
  ```sql
  UPDATE stock SET available = available - 1, reserved = reserved + 1
  WHERE product_id = ? AND available >= 1
  ```
- 0 rows updated → `OutOfStock`.
- The row lock lives for milliseconds; **no lock is ever held across a network call** (e.g. the bank).
- Compensation: `ReleaseStock` reverses it. Reservations have a TTL as a safety net.
- On `PickedUp` the reservation is consumed (`reserved - 1`).

### Payment
- **Authorize** when the order is placed, **capture at pickup**. Rule: *capture when we take on the first irreversible cost.* At pickup the courier is on the way and the order can no longer be cancelled. If capture is rejected, the package is still with the courier.
- `PickedUp` is the saga's **pivot**. Before it, steps are compensatable. After it, steps are retriable.

### Courier assignment
- **Nearest available courier**, using a spatial index (`GEOSEARCH` on Redis GEO), not an O(n) haversine scan.
- Assignment uses a conditional update, so a courier can't be assigned twice:
  ```sql
  UPDATE courier SET status = 'ASSIGNED', order_id = ?
  WHERE id = ? AND status = 'AVAILABLE'
  ```
  0 rows → try the next candidate.
- On `Delivered` the courier goes back to `AVAILABLE`.
- **Locations live in Redis, not Postgres.** 600 updates/s would create MVCC dead tuples and vacuum pressure. Locations are ephemeral: Redis is the primary store for the *latest* position, persistence is off (stale positions are worse than none), and `lastSeenAt` filters out stale couriers. The send interval is adaptive (on movement, more often during a delivery).
- Redis down is a **technical** failure → retry with backoff. We do **not** publish `NoCourierAvailable`. The saga timeout catches long outages.

### Delivery (courier app)
- `POST /deliveries/{id}/pickup` and `/deliver` are synchronous, because the courier needs a confirmation.
- They are idempotent through **state transitions**: `UPDATE … SET status = 'PICKED_UP' WHERE id = ? AND status = 'ASSIGNED'`.
  - Target state already reached → `200` (a retry, not an error)
  - Invalid transition (e.g. pickup after delivered) → `409`
- delivery-service does **not** call notification-service. It publishes `Delivered`, and notification listens.

### Order states

`PENDING → STOCK_RESERVED → PAYMENT_AUTHORIZED → COURIER_ASSIGNED → PICKED_UP → COMPLETED`, plus `CANCELLED` (before pickup) and `PAYMENT_DUE` (capture rejected after pickup).

## 7. Reliability

| Problem | Solution |
|---|---|
| DB write and Kafka publish can't be atomic (dual write) | **Transactional outbox**: the message goes to an `outbox` table in the same transaction, and a relay publishes it. `messageId` is generated **when the row is written**, so re-sends keep the same id. |
| Kafka delivers at least once, so duplicates happen | **Idempotent consumer**: every consuming service has its own `processed_messages` table. The duplicate check and the business change run in the **same local transaction**. Otherwise you either skip work forever or do it twice. |
| DB commit succeeded, offset commit didn't | The message is redelivered and `processed_messages` skips it. |
| Business failure (card declined, no courier) | Published as an event; the saga reacts. |
| Technical failure (DB / Redis down, timeout) | **Not** an event. Retry with backoff, then DLT. Publishing a failure event here would cancel orders that would have succeeded. |
| Stuck saga | Saga timeout as a safety net, not as the primary mechanism. |

Message metadata (`messageId`, `type`, `correlationId`, `causationId`, `occurredAt`, `source`) travels in a message envelope. Trace context travels in the W3C `traceparent` header.

## 8. Contract changes this implies

- `AssignCourier`: remove `courierId` (courier-service chooses it) and add pickup / delivery locations.
- `CourierAssigned`: remove `deliveryId` (delivery-service creates the delivery after this event).
- Add the missing messages from the catalog above.
- Move `MessageHeaders` out of the payloads into the envelope.

## 9. Open questions

- `POST /orders`: `201` with the final result, or `202 Accepted` + status polling?
- Price quote: stored in the DB or as a signed token on the client?
- Reservation TTL: how long, and who extends it while an order is legitimately in progress?
- Pricing: separate service from day one, or inside order-service until #25?
- Refund flow when delivery fails after pickup.
