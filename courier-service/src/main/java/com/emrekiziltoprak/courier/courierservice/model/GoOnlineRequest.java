package com.emrekiziltoprak.courier.courierservice.model;

import jakarta.validation.constraints.NotNull;

public record GoOnlineRequest(
        @NotNull(message = "Latitude is compulsory") Double latitude,
        @NotNull(message = "Longitude is compulsory") Double longitude
) {
}
