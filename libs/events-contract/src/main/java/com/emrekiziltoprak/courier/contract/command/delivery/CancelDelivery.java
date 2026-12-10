package com.emrekiziltoprak.courier.contract.command.delivery;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;

import java.util.Objects;
import java.util.UUID;

//when delivery is created, but we want to cancel the order,
//then we use it
@MessageType(name = "CancelDelivery")
public record CancelDelivery(UUID orderId) implements Command {
    public CancelDelivery {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
