package com.emrekiziltoprak.courier.contract.command.delivery;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.geo.Location;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "AssignDelivery")
public record AssignDelivery(UUID orderId,
                             UUID courierId,
                             Location pickupLocation,
                             Location dropoffLocation) implements Command {

    public AssignDelivery {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(courierId, "courierId cant be null");
        Objects.requireNonNull(pickupLocation, "pickupLocation cant be null");
        Objects.requireNonNull(dropoffLocation, "dropoffLocation cant be null");
    }
}
