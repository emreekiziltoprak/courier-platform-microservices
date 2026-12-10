package com.emrekiziltoprak.courier.contract.event.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PaymentCaptureFailed")
public record PaymentCaptureFailed(
        UUID orderId,
        String reason
) implements Event {

    public PaymentCaptureFailed {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(reason, "reason cant be null");
    }
}
