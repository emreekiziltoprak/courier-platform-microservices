package com.emrekiziltoprak.courier.contract.inventory;

import java.util.Objects;
import java.util.UUID;

public record UnavailableItem(UUID productId, int stock, int requestedAmount) {
    public UnavailableItem {
        Objects.requireNonNull(productId, "productId cant be null");

        if(stock >= requestedAmount) {
            throw new IllegalArgumentException("stock is greater than or equal to requested amount");
        }

        if(stock < 0)  {
            throw new IllegalArgumentException("stock cant be smaller than 0");
        }
        if(requestedAmount <=0) {
            throw new IllegalArgumentException("requested amount cant be smaller than or equal to 0");
        }
    }
}
