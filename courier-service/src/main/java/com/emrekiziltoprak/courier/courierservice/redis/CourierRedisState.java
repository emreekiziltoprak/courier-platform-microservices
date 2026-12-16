package com.emrekiziltoprak.courier.courierservice.redis;

import com.emrekiziltoprak.courier.courierservice.model.CourierStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Latest known snapshot of a courier, stored as JSON under {@code courier:state:{courierId}}.
 */
public record CourierRedisState(
        UUID courierId,
        CourierStatus status,
        double lat,
        double lon,
        double speed,
        double bearing,
        Instant updatedAt
) {
    public CourierRedisState {
        Objects.requireNonNull(courierId, "courierId cant be null");
        Objects.requireNonNull(status, "status cant be null");
        Objects.requireNonNull(updatedAt, "updatedAt cant be null");
    }
}