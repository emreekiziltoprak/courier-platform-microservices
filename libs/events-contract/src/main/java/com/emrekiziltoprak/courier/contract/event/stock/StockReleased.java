package com.emrekiziltoprak.courier.contract.event.stock;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;

import java.util.Objects;
import java.util.UUID;

@MessageType(name = "StockReleased")
public record StockReleased(UUID orderId) implements Event {
    public StockReleased {
        Objects.requireNonNull(orderId, "orderId cant be null");
    }
}
