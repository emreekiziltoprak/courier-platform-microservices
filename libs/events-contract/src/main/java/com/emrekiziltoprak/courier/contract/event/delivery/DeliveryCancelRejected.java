package com.emrekiziltoprak.courier.contract.event.delivery;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.order.CancellationReason;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "DeliveryCancelRejected")
public record DeliveryCancelRejected(UUID orderId) implements Event {
    public DeliveryCancelRejected {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
