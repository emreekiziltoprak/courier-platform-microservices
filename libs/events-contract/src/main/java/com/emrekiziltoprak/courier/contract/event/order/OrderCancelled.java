package com.emrekiziltoprak.courier.contract.event.order;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "OrderCancelled")
public record OrderCancelled(UUID orderId, CancellationReason reason) implements Event {
    public OrderCancelled {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(reason, "reason cant be null");
    }
}
