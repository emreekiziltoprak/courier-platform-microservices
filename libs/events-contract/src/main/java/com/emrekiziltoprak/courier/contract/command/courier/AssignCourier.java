package com.emrekiziltoprak.courier.contract.command.courier;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.geo.Location;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "AssignCourier")
public record AssignCourier(UUID orderId, Location pickupLocation, Location dropoffLocation) implements Command {
    public AssignCourier {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(pickupLocation, "pickupLocation cant be null");
        Objects.requireNonNull(dropoffLocation, "dropofflocation cant be null");

    }
}
