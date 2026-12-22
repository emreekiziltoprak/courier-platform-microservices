package com.emrekiziltoprak.courier.courierservice.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record NearbyCourier(
        UUID courierId,
        double latitude,
        double longitude,
        Instant lastSeenAt
) {
    public NearbyCourier {
        Objects.requireNonNull(courierId, "courierId cant be null");
        Objects.requireNonNull(lastSeenAt, "lastSeenAt cant be null");
    }
}
