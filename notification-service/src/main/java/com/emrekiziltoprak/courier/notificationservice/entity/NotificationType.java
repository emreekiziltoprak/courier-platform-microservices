package com.emrekiziltoprak.courier.notificationservice.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum NotificationType {
    COURIER_ASSIGNED("A courier has been assigned to your order"),
    PICKED_UP("Your order has been picked up and is on its way"),
    DELIVERED("Your order has been delivered"),
    PAYMENT_FAILED("Your payment could not be authorized");

    private final String message;
}
