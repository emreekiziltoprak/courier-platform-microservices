package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;

import java.util.List;
import java.util.UUID;

public interface OrderService {
    Order createOrder(UUID customerId, List<OrderItem> items, Location pickup, Location dropoff);
}
