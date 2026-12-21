package com.emrekiziltoprak.courier.inventoryservice.model;

import java.util.UUID;

public record StockResponse(
        UUID productId,
        int available,
        int reserved
) {}
