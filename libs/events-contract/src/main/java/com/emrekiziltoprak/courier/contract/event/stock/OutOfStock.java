package com.emrekiziltoprak.courier.contract.event.stock;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.inventory.UnavailableItem;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@MessageType(name = "OutOfStock")
public record OutOfStock(UUID orderId, List<UnavailableItem> items) implements Event {
    public OutOfStock {
        Objects.requireNonNull(orderId, "orderId cant be null");
        items = List.copyOf(items);

        if(items.isEmpty()){
            throw new IllegalArgumentException("items cant be empty");
        }
    }
}