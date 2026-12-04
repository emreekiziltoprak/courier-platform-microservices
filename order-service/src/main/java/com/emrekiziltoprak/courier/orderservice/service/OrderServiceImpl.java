package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.geo.Location;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.pricing.PriceCalculator;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final PriceCalculator priceCalculator;

    public OrderServiceImpl(OrderRepository orderRepository, PriceCalculator priceCalculator) {
        this.orderRepository = orderRepository;
        this.priceCalculator = priceCalculator;
    }

    @Override
    @Transactional
    public Order createOrder(UUID customerId, List<OrderItem> items, Location pickup, Location dropoff) {
        Amount total = priceCalculator.calculate(items, pickup, dropoff);
        Order order = Order.create(customerId, items, total, pickup, dropoff);
        return orderRepository.save(order);
    }
}
