package com.emrekiziltoprak.courier.courierservice.exception;

public class StaleCourierTransitionException extends RuntimeException {
    public StaleCourierTransitionException(String message) {
        super(message);
    }
}
