package com.emrekiziltoprak.courier.contract.event.order;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "OrderCompleted")
public record OrderCompleted(UUID orderId) implements Event {
    public OrderCompleted {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
