package com.emrekiziltoprak.courier.deliveryservice.exception;

import java.util.List;

public class DeliveryConflictException extends RuntimeException {
    private final List<String> details;

    public DeliveryConflictException(List<String> details) {
        super(String.join("; ", details));
        this.details = List.copyOf(details);
    }

    public List<String> getDetails() {
        return details;
    }
}
