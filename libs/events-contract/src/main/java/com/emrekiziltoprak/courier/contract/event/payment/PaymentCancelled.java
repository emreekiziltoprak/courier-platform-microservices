package com.emrekiziltoprak.courier.contract.event.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PaymentCancelled")
public record PaymentCancelled(UUID orderId) implements Event {
    public PaymentCancelled {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
