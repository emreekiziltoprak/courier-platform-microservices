package com.emrekiziltoprak.courier.orderservice.exception.handler;

public class IllegalOrderException extends RuntimeException {

    public IllegalOrderException(String message) {
        super(message);
    }
}
