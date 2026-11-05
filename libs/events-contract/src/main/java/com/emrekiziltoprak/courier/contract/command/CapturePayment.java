package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "CapturePayment")
public record CapturePayment(UUID orderId, UUID customerId, Amount totalAmount) implements Command {

    public CapturePayment {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(totalAmount, "totalAmount cant be null");
    }
}
