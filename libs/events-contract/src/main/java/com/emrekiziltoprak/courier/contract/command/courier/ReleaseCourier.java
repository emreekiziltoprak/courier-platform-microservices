package com.emrekiziltoprak.courier.contract.command.courier;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "ReleaseCourier")
public record ReleaseCourier(UUID orderId) implements Command {
    public ReleaseCourier {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
