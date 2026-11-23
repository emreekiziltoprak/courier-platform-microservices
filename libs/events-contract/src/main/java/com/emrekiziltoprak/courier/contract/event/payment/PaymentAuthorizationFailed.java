package com.emrekiziltoprak.courier.contract.event.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PaymentFailed")
public record PaymentFailed(
        UUID orderId,
        String reason
) implements Event {

    public PaymentFailed {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(reason, "reason cant be null");
    }
}
