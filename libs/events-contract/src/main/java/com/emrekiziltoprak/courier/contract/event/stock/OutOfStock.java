package com.emrekiziltoprak.courier.contract.event.stock;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.inventory.UnavailableItem;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@MessageType(name = "OutOfStock")
public record OutOfStock(UUID orderId) implements Event {
    public OutOfStock {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}