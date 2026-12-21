package com.emrekiziltoprak.courier.inventoryservice.model;

import java.util.Objects;
import java.util.UUID;

public record AddStockResponse(
        UUID productId
) {
    public AddStockResponse {
        Objects.requireNonNull(productId);
    }
}
