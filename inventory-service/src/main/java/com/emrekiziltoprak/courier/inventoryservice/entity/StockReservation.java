package com.emrekiziltoprak.courier.inventoryservice.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Getter
@Table(name = "stock_reservation")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockReservation {

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @EmbeddedId
    private StockReservationId id;

    private StockReservation(UUID orderId, UUID productId, int quantity) {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(productId, "productId cant be null");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive, was " + quantity);
        }
        this.id = new StockReservationId(orderId, productId);
        this.quantity = quantity;
        this.status = ReservationStatus.RESERVED;
        this.createdAt = Instant.now();
    }

    public static StockReservation of(UUID orderId, UUID productId, int quantity) {
        return new StockReservation(orderId, productId, quantity);
    }

    public void markReleased() {
        if (this.status != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Only RESERVED stock can be released, current: " + status);
        }
        this.status = ReservationStatus.RELEASED;
    }

    public void markConsumed() {
        if (this.status != ReservationStatus.RESERVED) {
            throw new IllegalStateException("Only RESERVED stock can be consumed, current: " + status);
        }
        this.status = ReservationStatus.CONSUMED;
    }

}
