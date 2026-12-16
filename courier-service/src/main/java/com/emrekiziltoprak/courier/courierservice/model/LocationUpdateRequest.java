package com.emrekiziltoprak.courier.courierservice.model;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Position and motion data sent periodically by the courier's phone.
 */
public record LocationUpdateRequest(
        @NotNull(message = "Latitude is compulsory") Double latitude,
        @NotNull(message = "Longitude is compulsory") Double longitude,
        @NotNull(message = "Speed is compulsory") @PositiveOrZero Double speed,
        @NotNull(message = "Bearing is compulsory")
        @DecimalMin("0") @DecimalMax(value = "360", inclusive = false) Double bearing
) {
}
