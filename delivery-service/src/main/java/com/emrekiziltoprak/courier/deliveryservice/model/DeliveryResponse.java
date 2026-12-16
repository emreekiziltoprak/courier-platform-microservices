package com.emrekiziltoprak.courier.deliveryservice.model;

import com.emrekiziltoprak.courier.contract.geo.Location;

import java.time.Instant;
import java.util.UUID;

public record DeliveryResponse(
        UUID deliveryId,
        UUID orderId,
        UUID courierId,
        DeliveryStatus status,
        Location pickupLocation,
        Location dropoffLocation,
        Instant pickedUpAt,
        Instant deliveredAt
) {
}
