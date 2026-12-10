package com.emrekiziltoprak.courier.contract.event.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PaymentAuthorizationFailed")
public record PaymentAuthorizationFailed(
        UUID orderId,
        String reason
) implements Event {

    public PaymentAuthorizationFailed {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(reason, "reason cant be null");
    }
}
