package com.emrekiziltoprak.courier.inventoryservice.model;

import jakarta.validation.constraints.Positive;

public record RestockRequest(
        @Positive int quantity
) {}
