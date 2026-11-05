package com.emrekiziltoprak.courier.contract.event;

import com.emrekiziltoprak.courier.contract.MessageType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PickedUp")
public record PickedUp(
        UUID orderId,
        UUID deliveryId,
        UUID courierId,
        Instant pickedUpAt
) implements Event {

    public PickedUp {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
        Objects.requireNonNull(pickedUpAt, "pickedUpAt cant be null");
    }
}
