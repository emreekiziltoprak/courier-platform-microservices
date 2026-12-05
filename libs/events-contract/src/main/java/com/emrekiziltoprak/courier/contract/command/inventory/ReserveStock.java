package com.emrekiziltoprak.courier.contract.command.inventory;

import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.inventory.StockItem;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@MessageType(name = "ReserveStock")
public record ReserveStock(List<StockItem> items, UUID orderId) implements Command {

    public ReserveStock {
        Objects.requireNonNull(orderId, "orderId cant be null");
        items = List.copyOf(items);
        if(items.isEmpty()){
            throw new IllegalArgumentException("items cant be empty");
        }
    }

}
