package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.Command;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.mapper.OrderMapper;
import com.emrekiziltoprak.courier.orderservice.model.CreateOrderRequest;
import com.emrekiziltoprak.courier.orderservice.model.OrderResponse;
import com.emrekiziltoprak.courier.orderservice.pricing.PriceCalculator;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final PriceCalculator priceCalculator;
    private final OrderMapper orderMapper;
    private final OutboxWriter outboxWriter;

    private String topicFor(Message message) {
        return switch (message) {
            case ReserveStock reserveStock -> {
                yield Topics.INVENTORY_COMMANDS;
            }

            case AuthorizePayment authorizePayment -> {
                yield Topics.PAYMENT_EVENTS;
            }
            default -> throw new IllegalStateException("Unexpected value: " + message);
        };
    }


    @Override
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest orderRequest) {

        //map to entities
        List<OrderItem> items = orderMapper.toOrderItem(orderRequest.items());
        //calc total
        Amount total = priceCalculator.calculate(items, orderRequest.pickup(), orderRequest.dropoff());

        Order order = Order.create(orderRequest.customerId(), items, total, orderRequest.pickup(), orderRequest.dropoff());
        //TODO:: trigger ReserveStockCommand for Inventory-service
        ReserveStock reserveStock = new ReserveStock(orderMapper.toStockItems(items), order.getId());
        outboxWriter.writeToDB("Order", topicFor(reserveStock), reserveStock);
        return orderMapper.toResponse(orderRepository.save(order));
    }

    @Override
    public Page<OrderResponse> getOrders(int page, int limit) {
        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return orderRepository.findAll(pageable).map(orderMapper::toResponse);
    }
}
