package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.model.CreateOrderRequest;
import com.emrekiziltoprak.courier.orderservice.model.OrderResponse;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.UUID;

public interface OrderService {
    OrderResponse createOrder(CreateOrderRequest orderRequest);

    Page<OrderResponse> getOrders(int page, int limit);
}
