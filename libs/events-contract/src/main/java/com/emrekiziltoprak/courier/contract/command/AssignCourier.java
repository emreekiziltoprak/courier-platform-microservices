package com.emrekiziltoprak.courier.contract.command;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.geo.Location;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "AssignCourier")
public record AssignCourier(UUID orderId, Location pickupLocation) implements Command {
    public AssignCourier {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(pickupLocation, "pickupLocation cant be null");
    }
}
