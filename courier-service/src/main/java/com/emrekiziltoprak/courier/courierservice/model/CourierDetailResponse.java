package com.emrekiziltoprak.courier.courierservice.model;

import com.emrekiziltoprak.courier.contract.geo.Location;

import java.time.Instant;
import java.util.UUID;

public record CourierDetailResponse(
        UUID id,
        String name,
        String surname,
        VehicleType vehicleType,
        CourierStatus status,
        UUID orderId,
        Location location,
        Instant lastSeenAt,
        boolean online
) {
}
