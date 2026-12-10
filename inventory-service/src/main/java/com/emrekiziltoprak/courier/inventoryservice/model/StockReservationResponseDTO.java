package com.emrekiziltoprak.courier.inventoryservice.model;


import com.emrekiziltoprak.courier.inventoryservice.entity.ReservationStatus;

import java.util.UUID;

public record StockReservationResponseDTO(
        UUID productId,
        UUID orderId,
        int quantity,
        ReservationStatus status
) {}
