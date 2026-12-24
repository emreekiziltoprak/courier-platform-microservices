package com.emrekiziltoprak.courier.orderservice.entity;

import com.emrekiziltoprak.courier.contract.event.stock.StockReleased;
import com.emrekiziltoprak.courier.domain.TransitionResult;
import com.emrekiziltoprak.courier.contract.event.order.CancellationReason;
import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.antlr.v4.runtime.atn.Transition;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order {

    @Id
    private UUID id;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OrderStatus status;

    @Column(name = "total_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalAmount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, updatable = false, length = 3)
    private String currency;

    @Column(name = "pickup_lat", nullable = false, updatable = false)
    private double pickupLat;

    @Column(name = "pickup_lon", nullable = false, updatable = false)
    private double pickupLon;

    @Column(name = "dropoff_lat", nullable = false, updatable = false)
    private double dropoffLat;

    @Column(name = "dropoff_lon", nullable = false, updatable = false)
    private double dropoffLon;

    @Column(name = "courier_id")
    private UUID courierId;

    @Column(name = "courier_deadline")
    private Instant courierDeadline;

    @Column(name = "delivery_id")
    private UUID deliveryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancellation_reason", length = 32)
    private CancellationReason cancellationReason;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @ElementCollection
    @CollectionTable(name = "order_item", joinColumns = @JoinColumn(name = "order_id"))
    private List<OrderItem> items = new ArrayList<>();
    private Instant paymentCapturedAt;

    private boolean stockReleased;
    private boolean paymentCancelled;
    private boolean courierReleased;

    private Order(UUID customerId, List<OrderItem> items, Amount total, Location pickup, Location dropoff) {
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(items, "items cant be null");
        Objects.requireNonNull(total, "total cant be null");
        Objects.requireNonNull(pickup, "pickup cant be null");
        Objects.requireNonNull(dropoff, "dropoff cant be null");
        if (items.isEmpty()) {
            throw new IllegalArgumentException("an order needs at least one item");
        }
        if (items.stream().map(OrderItem::productId).distinct().count() != items.size()) {
            throw new IllegalArgumentException("the same product cant appear twice, increase its quantity instead");
        }
        if (total.totalAmount().signum() <= 0) {
            throw new IllegalArgumentException("total must be positive, was " + total.totalAmount());
        }
        this.id = UUID.randomUUID();
        this.customerId = customerId;
        this.items = new ArrayList<>(items);
        this.totalAmount = total.totalAmount();
        this.currency = total.currency().getCurrencyCode();
        this.pickupLat = pickup.latitude();
        this.pickupLon = pickup.longitude();
        this.dropoffLat = dropoff.latitude();
        this.dropoffLon = dropoff.longitude();
        this.status = OrderStatus.PENDING;
        this.createdAt = Instant.now();
        this.updatedAt = this.createdAt;
    }

    public static Order create(UUID customerId, List<OrderItem> items, Amount total,
                               Location pickup, Location dropoff) {
        return new Order(customerId, items, total, pickup, dropoff);
    }

    public TransitionResult markStockReserved() {
        if (status == OrderStatus.STOCK_RESERVED) {
            return new TransitionResult.Idempotent();
        }
        if (status != OrderStatus.PENDING) {
            return stale("stock reserved");
        }
        transitionTo(OrderStatus.STOCK_RESERVED);
        return new TransitionResult.Applied();
    }

    public TransitionResult markPaymentAuthorized(Instant courierDeadline) {
        Objects.requireNonNull(courierDeadline, "courierDeadline cant be null");
        if (status == OrderStatus.PAYMENT_AUTHORIZED) {
            return new TransitionResult.Idempotent();
        }
        if (status != OrderStatus.STOCK_RESERVED) {
            return stale("payment authorized");
        }
        this.courierDeadline = courierDeadline;
        transitionTo(OrderStatus.PAYMENT_AUTHORIZED);
        return new TransitionResult.Applied();
    }

   /* public TransitionResult markOrderCancelled() {
        if(status != OrderStatus.CANCELLING) {
            return stale("cannot mark as cancelled except cancelling");
        }
        transitionTo(OrderStatus.CANCELLED);
        return new TransitionResult.Applied();
    }*/

    public TransitionResult assignCourier(UUID courierId) {
        Objects.requireNonNull(courierId, "courierId cant be null");
        if (status == OrderStatus.COURIER_ASSIGNED && courierId.equals(this.courierId)) {
            return new TransitionResult.Idempotent();
        }
        if (status != OrderStatus.PAYMENT_AUTHORIZED) {
            return stale("courier assigned");
        }
        this.courierId = courierId;
        this.courierDeadline = null;
        transitionTo(OrderStatus.COURIER_ASSIGNED);
        return new TransitionResult.Applied();
    }

    public TransitionResult expireCourierWait(Instant now) {
        Objects.requireNonNull(now, "now cant be null");
        if (status != OrderStatus.PAYMENT_AUTHORIZED || courierDeadline == null || !courierDeadline.isBefore(now)) {
            return stale("courier wait expiry");
        }
        this.courierDeadline = null;
        this.cancellationReason = CancellationReason.TIMEOUT;
        transitionTo(OrderStatus.CANCELLING);
        return new TransitionResult.Applied();
    }

    private void transitionTo(OrderStatus next) {
        this.status = next;
        this.updatedAt = Instant.now();
    }

    private TransitionResult stale(String transition) {
        return new TransitionResult.Stale(transition + " does not apply to status " + status);
    }

    public List<OrderItem> getItems() {
        return List.copyOf(items);
    }

    public Amount getTotal() {
        return new Amount(totalAmount, Currency.getInstance(currency));
    }

    public Location getPickup() {
        return new Location(pickupLat, pickupLon);
    }

    public Location getDropoff() {
        return new Location(dropoffLat, dropoffLon);
    }



    public TransitionResult assignDelivery(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        if (this.deliveryId != null && this.deliveryId.equals(deliveryId)) {
            return new TransitionResult.Idempotent();
        }
        //only transition from courier-assigned to -> delivery-assigned
        if (!this.status.equals(OrderStatus.COURIER_ASSIGNED)) {
            return stale("delivery assigned");
        }
        this.deliveryId = deliveryId;
        transitionTo(OrderStatus.DELIVERY_ASSIGNED);
        return new TransitionResult.Applied();
    }

    public TransitionResult markPickedUp() {

        if (!this.status.equals(OrderStatus.DELIVERY_ASSIGNED)) {
            return new TransitionResult.Stale("cannot capture payment except delivery assigned status");
        }

        transitionTo(OrderStatus.PICKED_UP);
        return new TransitionResult.Applied();
    }

    public TransitionResult markStockReleased() {

        if(this.stockReleased) {
            return new TransitionResult.Idempotent();
        }
        else if(this.status != OrderStatus.CANCELLING){
            return stale("stock released");
        }
        this.stockReleased = true;
        return new TransitionResult.Applied();
    }
    public TransitionResult markPaymentCancelled() {
        if(this.paymentCancelled) {
            return new TransitionResult.Idempotent();
        }
        else if(this.status != OrderStatus.CANCELLING){
            return stale("payment cancelled");
        }
        this.paymentCancelled = true;
        return new TransitionResult.Applied();
    }

    public TransitionResult markCourierReleased() {
        if(this.courierReleased) {
            return new TransitionResult.Idempotent();
        }
        else if(this.status != OrderStatus.CANCELLING){
            return stale("courier released");
        }
        this.courierReleased = true;
        return new TransitionResult.Applied();
    }

    public TransitionResult markPaymentCaptured(Instant now) {
        Objects.requireNonNull(now, "now cant be null");
        if (paymentCapturedAt != null) {
            return new TransitionResult.Idempotent();
        }
        if (status != OrderStatus.PICKED_UP && status != OrderStatus.COMPLETED) {
            return stale("payment captured");
        }
        this.paymentCapturedAt = now;
        this.updatedAt = now;
        return new TransitionResult.Applied();
    }
    
    public void cancelIfAllReleased() {
        if (stockReleased && paymentCancelled && courierReleased) {
            transitionTo(OrderStatus.CANCELLED);
        }
    }

    public TransitionResult markCompleted(Instant deliveredAt) {
        if(this.status != OrderStatus.PICKED_UP) {
            return stale("cannot complete order except picked up status");
        }
        this.transitionTo(OrderStatus.COMPLETED);
        return new TransitionResult.Applied();
    }


}
