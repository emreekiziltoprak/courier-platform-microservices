package com.emrekiziltoprak.courier.inventoryservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "stock")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Stock {

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(nullable = false)
    private int available;

    @Column(nullable = false)
    private int reserved;

    @Column(name="stock_name", nullable = false)
    private String stockName;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    private Stock(UUID productId, int available, String stockName) {
        Objects.requireNonNull(productId, "productId cant be null");
        Objects.requireNonNull(stockName, "stockname cant be null");
        if (available < 0) {
            throw new IllegalArgumentException("available cant be negative, was " + available);
        }
        this.productId = productId;
        this.available = available;
        this.stockName = stockName;
        this.reserved = 0;
        this.updatedAt = Instant.now();
    }

    public void restock(int quantity) {
        validatePositiveQuantity(quantity);
        this.available = Math.addExact(this.available, quantity);
        this.updatedAt = Instant.now();
    }

    public void reserve(int quantity) {
        validatePositiveQuantity(quantity);
        if (this.available < quantity) {
            throw new IllegalStateException("Insufficient stock for product " + productId);
        }
        this.available -= quantity;
        this.reserved += quantity;
        this.updatedAt = Instant.now();
    }

    public void release(int quantity) {
        validatePositiveQuantity(quantity);
        if (this.reserved < quantity) {
            throw new IllegalStateException("Cannot release more than reserved for product " + productId);
        }
        this.reserved -= quantity;
        this.available += quantity;
        this.updatedAt = Instant.now();
    }

    public void consume(int quantity) {
        validatePositiveQuantity(quantity);
        if (this.reserved < quantity) {
            throw new IllegalStateException("Cannot consume more than reserved for product " + productId);
        }
        this.reserved -= quantity;
        this.updatedAt = Instant.now();
    }

    private void validatePositiveQuantity(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive, was " + quantity);
        }
    }

    public static Stock of(UUID productId, int available, String stockName) {
        return new Stock(productId, available, stockName);
    }
}
