package com.emrekiziltoprak.courier.deliveryservice.exception;

public class StaleDeliveryTransitionException extends RuntimeException {
    public StaleDeliveryTransitionException(String reason) {
        super(reason);
    }
}
