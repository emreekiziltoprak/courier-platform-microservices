package com.emrekiziltoprak.courier.orderservice.model;

import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record OrderResponse(UUID orderId, OrderStatus status, BigDecimal totalAmount, String currency) {

    public static OrderResponse from(Order order) {
        return new OrderResponse(order.getId(), order.getStatus(), order.getTotalAmount(),
                order.getTotal().currency().getCurrencyCode());
    }
}
