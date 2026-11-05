package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "CancelPayment")
public record CancelPayment(UUID orderId, UUID customerId, Amount totalAmount) implements Command {

    public CancelPayment {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(totalAmount, "totalAmount cant be null");
    }
}
