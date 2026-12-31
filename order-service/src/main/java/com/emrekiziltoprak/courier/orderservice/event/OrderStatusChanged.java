package com.emrekiziltoprak.courier.orderservice.event;

import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;

import java.util.UUID;

public record OrderStatusChanged(UUID orderId, OrderStatus status) {
}
