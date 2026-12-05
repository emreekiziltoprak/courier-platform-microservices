package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.mapper.OrderMapper;
import com.emrekiziltoprak.courier.orderservice.model.CreateOrderRequest;
import com.emrekiziltoprak.courier.orderservice.model.OrderResponse;
import com.emrekiziltoprak.courier.orderservice.pricing.PriceCalculator;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final PriceCalculator priceCalculator;
    private final OrderMapper orderMapper;


    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest orderRequest) {

        List<OrderItem> items = orderMapper.toOrderItem(orderRequest.items());

        Amount total = priceCalculator.calculate(items, orderRequest.pickup(), orderRequest.dropoff());
        Order order = Order.create(orderRequest.customerId(), items, total, orderRequest.pickup(), orderRequest.dropoff());
        return orderMapper.toResponse(orderRepository.save(order));
    }
}
