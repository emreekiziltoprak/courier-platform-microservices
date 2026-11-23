package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageType;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "ReleaseCourier")
public record ReleaseCourier(UUID orderId) implements Command {
    public ReleaseCourier {
        Objects.requireNonNull(orderId);
    }
}
