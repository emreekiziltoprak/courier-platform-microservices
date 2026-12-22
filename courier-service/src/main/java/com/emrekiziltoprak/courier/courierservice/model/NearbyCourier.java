package com.emrekiziltoprak.courier.courierservice.model;

import java.util.Objects;
import java.util.UUID;

public record NearbyCourier(
        UUID courierId,
        double distanceKm,
        double latitude,
        double longitude
) {
    public NearbyCourier {
        Objects.requireNonNull(courierId, "courierId cant be null");
    }
}
