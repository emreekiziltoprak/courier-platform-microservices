package com.emrekiziltoprak.courier.contract.event.delivery;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "DeliveryAssigned")
public record DeliveryAssigned(
        UUID orderId,
        UUID deliveryId
) implements Event {

    public DeliveryAssigned {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
    }
}
