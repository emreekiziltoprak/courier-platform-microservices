package com.emrekiziltoprak.courier.courierservice.exception;

import java.util.UUID;

public class CourierNotFoundException extends RuntimeException {
    public CourierNotFoundException(UUID courierId) {
        super("Courier " + courierId + " not found");
    }
}
