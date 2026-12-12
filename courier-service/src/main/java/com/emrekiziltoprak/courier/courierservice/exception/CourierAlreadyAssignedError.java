package com.emrekiziltoprak.courier.courierservice.exception;

public class CourierAlreadyAssignedError extends RuntimeException {
    public CourierAlreadyAssignedError(String s) {
        super(s);
    }
}
