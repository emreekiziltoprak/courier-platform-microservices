package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageHeaders;
import com.emrekiziltoprak.courier.contract.MessageType;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "AssignCourier")
public record AssignCourier(MessageHeaders headers,UUID orderId, UUID customerId, UUID courierId) implements Command {
    public AssignCourier {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
    }
}
