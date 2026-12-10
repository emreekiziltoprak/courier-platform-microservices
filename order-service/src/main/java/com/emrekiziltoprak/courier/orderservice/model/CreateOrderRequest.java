package com.emrekiziltoprak.courier.orderservice.model;

import com.emrekiziltoprak.courier.contract.geo.Location;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(
        @NotNull UUID customerId,
        @NotEmpty List<@NotNull @Valid Item> items,
        @NotNull Location pickup,
        @NotNull Location dropoff
) {
    public record Item(@NotNull UUID productId, @Positive int quantity) {
    }
}
