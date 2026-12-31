package com.emrekiziltoprak.courier.contract.event.order;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.contract.payment.Amount;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "OrderCreated")
public record OrderCreated(
        UUID orderId,
        UUID customerId,
        Amount totalAmount,
        Location pickupAddress,
        Location deliveryAddress
) implements Event {

    public OrderCreated {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Objects.requireNonNull(customerId, "customerId cant be null");
        Objects.requireNonNull(totalAmount, "totalAmount cant be null");
        Objects.requireNonNull(pickupAddress, "pickupAddress cant be null");
        Objects.requireNonNull(deliveryAddress, "deliveryAddress cant be null");
    }
}
