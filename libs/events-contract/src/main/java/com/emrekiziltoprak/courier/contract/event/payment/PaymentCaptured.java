package com.emrekiziltoprak.courier.contract.event.payment;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "PaymentCaptured")
public record PaymentCaptured(
        UUID orderId,
        UUID paymentId,
        Amount capturedAmount
) implements Event {

    public PaymentCaptured {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(paymentId, "paymentId cant be null");
        Objects.requireNonNull(capturedAmount, "capturedAmount cant be null");
    }
}
