package com.emrekiziltoprak.courier.contract.event;

import com.emrekiziltoprak.courier.contract.MessageType;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "CourierAssigned")
public record CourierAssigned(
        UUID orderId,
        UUID courierId
) implements Event {

    public CourierAssigned {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
    }
}
