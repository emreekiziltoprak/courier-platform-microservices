package com.emrekiziltoprak.courier.deliveryservice.exception;

import java.util.UUID;

public class DeliveryNotFoundException extends RuntimeException {
    public DeliveryNotFoundException(UUID deliveryId) {
        super("Delivery " + deliveryId + " not found");
    }
}
