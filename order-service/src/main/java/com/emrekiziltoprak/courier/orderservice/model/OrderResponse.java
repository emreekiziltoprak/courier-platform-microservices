package com.emrekiziltoprak.courier.orderservice.model;

import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderResponse(UUID orderId, OrderStatus status, List<OrderItem> items, BigDecimal totalAmount,
                            String currency) {

}
