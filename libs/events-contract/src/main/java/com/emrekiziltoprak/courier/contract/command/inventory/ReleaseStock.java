package com.emrekiziltoprak.courier.contract.command.inventory;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "ReleaseStock")
public record ReleaseStock(UUID orderId) implements Command {
    public ReleaseStock {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
