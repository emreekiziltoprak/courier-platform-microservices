package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

//when delivery is created, but we want to cancel the order,
//then we use it
@MessageType(name = "CancelDelivery")
public record CancelDelivery(UUID orderId) implements Command {
    public CancelDelivery {
        Objects.requireNonNull(orderId);
    }
}
