# Courier Platform – Architecture

> Status: living document. Decisions that are hard to reverse get an ADR in `docs/adr/`.

## 1. Scope

The first version covers one end-to-end flow:

1. A customer places an order (items from a store, pickup address, delivery address).
2. The price is calculated.
3. Stock is reserved.
4. The amount is blocked (authorized) on the customer's card.
5. The nearest suitable courier is assigned, and a delivery task is opened for them.
6. The courier picks the package up → **the payment is captured**.
7. The courier delivers the package → the customer is notified.

The customer can cancel until the package is picked up.

### Non-goals (for now)

- Live map tracking for the customer
- Customer cancellation after pickup, refunds after a failed delivery
- Invoicing (would listen to `PaymentCaptured`)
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
| **delivery-service** | Physical task: assigned → picked up → delivered | deliveries | Commands / events, REST from courier app |
| **notification-service** | Sends notifications, no business rules | sent notifications | Events (in) |

Each service owns its database. No service reads another service's tables.

## 3. Communication

- **Core flow → orchestration.** `order-service` drives the saga: it sends commands and reacts to their outcomes. One place knows where an order is and decides whether it continues or is cancelled.
- **Side effects → choreography.** Notification (and later tracking) only listen to events. `order-service` does not know they exist.
- **Sync only when the caller needs the answer now:** price quote, courier app actions, queries.
- **Commands** are imperative (`AssignCourier`), go to one owner and may be rejected. **Events** are past tense (`CourierAssigned`), immutable facts, any number of listeners.
- An event is never "sent to" a service. If we publish X so that Y does Z, it should be a command.
- **Ids are shared, details stay with their owner.** order-service stores the `courierId` it learns, but the courier's phone or location stay in courier-service.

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
    O->>I: ReserveStock(items)
    I-->>O: StockReserved
    O->>P: AuthorizePayment(amount)
    P-->>O: PaymentAuthorized
    O->>K: AssignCourier(pickup, dropoff)
    Note over O: courier wait timer starts (5 min)
    K-->>O: CourierAssigned(courierId)
    O->>O: still alive? save courierId, timer stops
    O->>D: AssignDelivery(courierId, pickup, dropoff)
    D-->>O: DeliveryAssigned(deliveryId)
    R->>D: POST /deliveries/{id}/pickup
    D-->>O: PickedUp (pivot)
    O->>P: CapturePayment(amount)
    P-->>O: PaymentCaptured
    R->>D: POST /deliveries/{id}/deliver
    D-->>O: Delivered → order COMPLETED
    D-->>K: Delivered → courier AVAILABLE
    D-->>N: Delivered → notify customer
```

### No courier: rejected or timed out

```mermaid
sequenceDiagram
    participant O as order-service
    participant I as inventory
    participant P as payment
    participant K as courier
    participant N as notification

    O->>K: AssignCourier(pickup, dropoff)
    alt courier-service answers "nobody available"
        K-->>O: NoCourierAvailable
    else no answer within 5 min (unknown, maybe assigned or not)
        O->>K: ReleaseCourier
        K-->>O: CourierReleased (also when nobody was assigned)
    end
    par release money
        O->>P: CancelPayment
        P-->>O: PaymentCancelled
    and release stock
        O->>I: ReleaseStock
        I-->>O: StockReleased
    end
    O->>O: order CANCELLED
    O-->>N: OrderCancelled(NO_COURIER_AVAILABLE or TIMEOUT)
    Note over O,K: A late CourierAssigned is ignored, the order is already cancelled
```

### Customer cancels before pickup

Ask delivery **first**. If the money were released before delivery confirms, a package that was picked up in the meantime would be delivered for free.

```mermaid
sequenceDiagram
    actor C as Customer
    participant O as order-service
    participant D as delivery
    participant I as inventory
    participant P as payment
    participant K as courier
    participant N as notification

    C->>O: cancel order
    O->>D: CancelDelivery
    alt package not picked up yet
        D-->>O: DeliveryCancelled
        par release money
            O->>P: CancelPayment
            P-->>O: PaymentCancelled
        and release stock
            O->>I: ReleaseStock
            I-->>O: StockReleased
        and release courier
            O->>K: ReleaseCourier
            K-->>O: CourierReleased
        end
        O->>O: order CANCELLED
        O-->>N: OrderCancelled(CUSTOMER_REQUEST)
    else already picked up
        D-->>O: DeliveryCancelRejected
        Note over O: nothing is undone, delivery continues, customer is told it can't be cancelled
    end
```

### All failures

| Situation | Handling |
|---|---|
| `OutOfStock` | Order `CANCELLED` (`OUT_OF_STOCK`) |
| `PaymentAuthorizationFailed` | `ReleaseStock` → `CANCELLED` (`PAYMENT_DECLINED`) |
| `NoCourierAvailable` | `CancelPayment` + `ReleaseStock` → `CANCELLED` (`NO_COURIER_AVAILABLE`) |
| No answer to `AssignCourier` within 5 min | A timeout means *unknown*, not *no*. `ReleaseCourier` + `CancelPayment` + `ReleaseStock` → `CANCELLED` (`TIMEOUT`). A late `CourierAssigned` is ignored. |
| Customer cancels before pickup | `CancelDelivery` first. `DeliveryCancelled` → release money, stock and courier. `DeliveryCancelRejected` → undo nothing, delivery continues. |
| Customer cancels after pickup | Rejected with `409`; `PickedUp` is the point of no return |
| Capture fails technically | Retry with backoff until it succeeds (steps after the pivot are retriable, not compensatable) |
| Capture fails for a business reason (card cancelled) | `PaymentCaptureFailed` → order `PAYMENT_DUE` → operations process (ask for another card, block new orders, alert) |

## 5. Message catalog

Every command gets an event for **each** outcome; otherwise the sender waits until its timeout. Compensations answer even when there was nothing to undo.

| Command | Sender → owner | Success | Business failure |
|---|---|---|---|
| `ReserveStock(orderId, items)` | order → inventory | `StockReserved` | `OutOfStock(unavailableItems)` |
| `ReleaseStock(orderId)` | order → inventory | `StockReleased` | – (compensation) |
| `AuthorizePayment(orderId, customerId, amount)` | order → payment | `PaymentAuthorized` | `PaymentAuthorizationFailed(reason)` |
| `CancelPayment(orderId)` | order → payment | `PaymentCancelled` | `PaymentCancelRejected` (already captured; should never happen, so it is also logged as a warning) |
| `CapturePayment(orderId, amount)` | order → payment | `PaymentCaptured` | `PaymentCaptureFailed(reason)` |
| `AssignCourier(orderId, pickup, dropoff)` | order → courier | `CourierAssigned(courierId)` | `NoCourierAvailable` |
| `ReleaseCourier(orderId)` | order → courier | `CourierReleased` | – (compensation) |
| `AssignDelivery(orderId, courierId, pickup, dropoff)` | order → delivery | `DeliveryAssigned(deliveryId)` | – |
| `CancelDelivery(orderId)` | order → delivery | `DeliveryCancelled` | `DeliveryCancelRejected` (already picked up) |

`CancelDelivery` is the one compensation that can be rejected, because pickup is the point of no return. That is why it goes first.

Events without a command: `OrderCreated`, `OrderCompleted`, `OrderCancelled(reason)` (order), `PickedUp`, `Delivered` (delivery).

**No "negative" event for order creation.** A rejected `POST /orders` changes nothing, so it is a synchronous 4xx, not an event.

### Topics and keys

| Topic | Key | Content |
|---|---|---|
| `inventory.commands`, `payment.commands`, `courier.commands`, `delivery.commands` | `orderId` | Commands, grouped by the owning service |
| `order.events`, `inventory.events`, `payment.events`, `courier.events`, `delivery.events` | `orderId` | Events, grouped by the source service |
| `courier.locations` | `courierId` | High-volume location updates |

Kafka keeps order only **within one partition of one topic**. Keying by `orderId` keeps one order's messages in order *inside each topic*: courier-service always reads `AssignCourier` before `ReleaseCourier`. **Across topics there is no order**: a service that listens to two topics can see a later event first. That is one more reason why order-service, not the listeners, decides what happens next.

One topic per *event type* would even lose the order between, for example, `PaymentAuthorized` and `PaymentAuthorizationFailed`.

## 6. Key design decisions

### Price
- Fetched **synchronously** before the order is saved: a decision needs its data at decision time.
- The price is **never** taken from the client. Later the client sends a `quoteId`, and the server owns the price.

### Stock (inventory-service)
- Reserve with an **atomic conditional update** per item. The check and the write are one step, so there is no check-then-act race:
  ```sql
  UPDATE stock SET available = available - :qty, reserved = reserved + :qty
  WHERE product_id = :productId AND available >= :qty
  ```
- All items of one order are reserved in **one transaction**. If any item updates 0 rows, the whole reservation rolls back and `OutOfStock` lists the missing items.
- The row lock lives for milliseconds; **no lock is ever held across a network call** (e.g. the bank).
- Compensation: `ReleaseStock` reverses it. Reservations have a TTL as a safety net.
- On `PickedUp` the reservation is consumed (`reserved - qty`).

### Payment
- **Authorize** when the order is placed, **capture at pickup**. Rule: *capture when we take on the first irreversible cost.* At pickup the courier is on the way and the order can no longer be cancelled.
- `PickedUp` is the saga's **pivot**. Before it, steps are compensatable. After it, steps are retriable.

### Courier assignment
- `AssignCourier` carries **pickup and dropoff**. Nearest-to-pickup alone is not enough: a courier on a bike two minutes from the store is the wrong choice for a dropoff 15 km away.
- Candidates come from a spatial index (`GEOSEARCH` on Redis GEO), not an O(n) haversine scan.
- Assignment uses a conditional update, so a courier can't be assigned twice:
  ```sql
  UPDATE courier SET status = 'ASSIGNED', order_id = ?
  WHERE id = ? AND status = 'AVAILABLE'
  ```
  0 rows → try the next candidate.
- `ReleaseCourier` carries the **`orderId`, not the `courierId`**: after a timeout order-service may never have heard the courier's id, and a late "release courier X" could free X from a newer order. courier-service looks up "order 3 → courier X" itself.
- On `Delivered` the courier goes back to `AVAILABLE`.
- **Locations live in Redis, not Postgres.** 600 updates/s would create MVCC dead tuples and vacuum pressure. Locations are ephemeral: Redis is the primary store for the *latest* position, persistence is off (stale positions are worse than none), and `lastSeenAt` filters out stale couriers. The send interval is adaptive (on movement, more often during a delivery).
- Redis down is a **technical** failure → retry with backoff. We do **not** publish `NoCourierAvailable`. The courier wait timer catches long outages.

### Delivery
- The delivery task is opened by order-service with **`AssignDelivery`**, not by delivery-service listening to `CourierAssigned`. Before sending a courier on the road, delivery needs two answers: *who goes?* (courier-service knows) and *is the order still valid?* (only order-service knows). Example: order-service cancels at 5:00 after its timeout, and a late "courier found" arrives at 5:01. order-service ignores it and nobody is sent out.
- order-service checks the order's state and writes the new state, the `AssignDelivery` outbox row and the processed message id in **one transaction**. If a cancel and a "courier found" race, the database applies one of them first; there is no third outcome.
- `POST /deliveries/{id}/pickup` and `/deliver` are synchronous, because the courier needs a confirmation.
- They are idempotent through **state transitions**: `UPDATE … SET status = 'PICKED_UP' WHERE id = ? AND status = 'ASSIGNED'`.
  - Target state already reached → `200` (a retry, not an error)
  - Invalid transition (e.g. pickup after delivered) → `409`
- delivery-service does **not** call notification-service. It publishes `Delivered`, and notification listens.

### Order states

`PENDING → STOCK_RESERVED → PAYMENT_AUTHORIZED → COURIER_ASSIGNED → DELIVERY_ASSIGNED → PICKED_UP → COMPLETED`, plus `CANCELLING → CANCELLED` (before pickup, while waiting for the compensations to answer) and `PAYMENT_DUE` (capture rejected after pickup).

## 7. Reliability

| Problem | Solution |
|---|---|
| DB write and Kafka publish can't be atomic (dual write) | **Transactional outbox**: the message goes to an `outbox` table in the same transaction, and a relay publishes it. `messageId` is generated **when the row is written**, so re-sends keep the same id. |
| Kafka delivers at least once, so duplicates happen | **Idempotent consumer**: every consuming service has its own `processed_messages` table. The duplicate check and the business change run in the **same local transaction**. Otherwise you either skip work forever or do it twice. |
| DB commit succeeded, offset commit didn't | The message is redelivered and `processed_messages` skips it. |
| Business failure (card declined, no courier) | Published as an event; the saga reacts. |
| Technical failure (DB / Redis down) | **Not** an event. Retry with backoff, then DLT. Publishing a failure event here would cancel orders that would have succeeded. |
| No answer at all | A timeout is an *unknown*, not a failure. Compensate as if the step might have happened (e.g. `ReleaseCourier`). |

Message metadata (`messageId`, `type`, `correlationId`, `causationId`, `occurredAt`, `source`) travels in a message envelope. Trace context travels in the W3C `traceparent` header.

## 8. Contract follow-ups

- `CancellationReason`: add `CUSTOMER_REQUEST`.
- `CourierAssigned`: drop `pickupLocation` (order-service already knows it).
- `CapturePayment`: rename `totalAmount` → `captureAmount`.
- `MessageHeaders`: add `causationId`.
- `sealed`: one sealed interface per package (e.g. `PaymentEvent` in `event.payment`). A sealed interface can't permit classes in other packages unless the library becomes a named module.

## 9. Open questions

- notification-service needs the `customerId` for `Delivered` and `OrderCancelled`. Should it remember it from `OrderCreated`, or should those events carry it?
- After a rejected capture, should the courier still deliver, or should delivery wait for the capture result?
- `POST /orders`: `201` with the final result, or `202 Accepted` + status polling?
- Price quote: stored in the DB or as a signed token on the client?
- Reservation TTL: how long, and who extends it while an order is legitimately in progress?
- Pricing: separate service from day one, or inside order-service until #25?
- Refund flow when delivery fails after pickup.

## 10. Payment-service follow-ups

- Ask the aggregate before calling the bank: a duplicate `CapturePayment` / `CancelPayment` must be answered from the stored state without a second bank call.
- Make the service act on `TransitionResult`: `Applied` → save + event, `Idempotent` → no save + same event, `Stale` / `Conflict` → no save + warning log + rejection event.
- `cancelPayment` is not implemented yet (`PaymentCancelled` / `PaymentCancelRejected`).
