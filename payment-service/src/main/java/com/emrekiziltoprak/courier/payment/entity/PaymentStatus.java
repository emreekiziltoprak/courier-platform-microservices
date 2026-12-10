package com.emrekiziltoprak.courier.payment.entity;

public enum PaymentStatus {
    INITIATED,
    AUTHORIZED,
    AUTHORIZATION_FAILED,
    CAPTURED,
    CAPTURE_FAILED,
    CANCELLED
}
