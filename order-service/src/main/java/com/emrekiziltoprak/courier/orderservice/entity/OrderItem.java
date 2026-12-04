package com.emrekiziltoprak.courier.orderservice.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.UUID;

@Embeddable
public record OrderItem(
        @Column(name = "product_id", nullable = false) UUID productId,
        @Column(nullable = false) int quantity
) {
    public OrderItem {
        Objects.requireNonNull(productId, "productId cant be null");
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive, was " + quantity);
        }
    }
}
