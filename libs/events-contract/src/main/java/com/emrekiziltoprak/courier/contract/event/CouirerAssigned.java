package com.emrekiziltoprak.courier.contract.event;

import com.emrekiziltoprak.courier.contract.MessageHeaders;
import com.emrekiziltoprak.courier.contract.MessageType;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "CourierAssigned")
public record CouirerAssigned(
        MessageHeaders headers,
        UUID orderId,
        UUID deliveryId,
        UUID courierId
) implements Event {

    public CouirerAssigned {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
    }
}
