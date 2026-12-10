package com.emrekiziltoprak.courier.contract.event.delivery;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;
@MessageType(name = "DeliveryCancelled")
public record DeliveryCancelled(UUID orderId) implements Event {
    public DeliveryCancelled {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
