package com.emrekiziltoprak.courier.courierservice.exception;

import java.util.List;

public class CourierConflictException extends RuntimeException {
    private final List<String> details;

    public CourierConflictException(List<String> details) {
    super(String.join("; ", details));
    this.details = List.copyOf(details);
    }
    public List<String> getDetails() {
        return details;
    }
}
