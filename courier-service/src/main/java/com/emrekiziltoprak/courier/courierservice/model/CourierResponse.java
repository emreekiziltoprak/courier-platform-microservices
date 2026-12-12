package com.emrekiziltoprak.courier.courierservice.model;

import java.time.Instant;
import java.util.UUID;

public record CourierResponse(
        UUID id, String name, String surname, CourierStatus status,
        VehicleType vehicleType, String phoneNumber, Double currentLat,
        Double currentLon, Instant locationUpdatedAt, Double speed,
        Double bearing
) {
};