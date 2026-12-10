package com.emrekiziltoprak.courier.orderservice.entity;

public enum OrderStatus {
    PENDING,
    STOCK_RESERVED,
    PAYMENT_AUTHORIZED,
    COURIER_ASSIGNED,
    DELIVERY_ASSIGNED,
    PICKED_UP,
    COMPLETED,
    CANCELLING,
    CANCELLED,
    PAYMENT_DUE
}
