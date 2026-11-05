package com.emrekiziltoprak.courier.contract.event;

import com.emrekiziltoprak.courier.contract.MessageType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@MessageType(name = "Delivered")
public record Delivered(
        UUID orderId,
        UUID deliveryId,
        UUID courierId,
        Instant deliveredAt
) implements Event {

    public Delivered {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
        Objects.requireNonNull(deliveredAt, "deliveredAt cant be null");
    }
}
