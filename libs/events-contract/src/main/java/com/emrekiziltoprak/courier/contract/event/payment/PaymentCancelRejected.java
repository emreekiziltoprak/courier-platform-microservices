package com.emrekiziltoprak.courier.contract.event.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PaymentCancelRejected")
public record PaymentCancelRejected(UUID orderId) implements Event {
    public PaymentCancelRejected {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
