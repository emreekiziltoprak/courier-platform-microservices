package com.emrekiziltoprak.courier.contract.inventory;

import java.util.Objects;
import java.util.UUID;

public record StockItem(UUID productId,int quantity) {
    public StockItem {
        Objects.requireNonNull(productId, "product id cant be null");
        if(quantity<=0) throw new IllegalArgumentException("quantity cant be smaller than or equal to 0");
    }
}