package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageType;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "CancelPayment")
public record CancelPayment(UUID orderId) implements Command {

    public CancelPayment {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
