package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.*;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.event.order.OrderCreated;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderItem;
import com.emrekiziltoprak.courier.orderservice.mapper.OrderMapper;
import com.emrekiziltoprak.courier.orderservice.model.CreateOrderRequest;
import com.emrekiziltoprak.courier.orderservice.model.OrderResponse;
import com.emrekiziltoprak.courier.orderservice.pricing.PriceCalculator;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final PriceCalculator priceCalculator;
    private final OrderMapper orderMapper;
    private final OutboxWriter outboxWriter;
    private final ApplicationEventPublisher eventPublisher;

    private String topicFor(Message message) {
        return switch (message) {
            case ReserveStock reserveStock -> {
                yield Topics.INVENTORY_COMMANDS;
            }

            case AuthorizePayment authorizePayment -> {
                yield Topics.PAYMENT_EVENTS;
            }

            case OrderCreated orderCreated -> {
                yield Topics.ORDER_EVENTS;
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
        OrderCreated orderCreated = new OrderCreated(order.getId(), order.getCustomerId(), order.getTotal(),
                order.getPickup(), orderRequest.dropoff());
        outboxWriter.writeToDB("Order", topicFor(reserveStock), reserveStock);
        outboxWriter.writeToDB("Order", topicFor(orderCreated), orderCreated);
        eventPublisher.publishEvent(orderCreated);
        return orderMapper.toResponse(orderRepository.save(order));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponse> getOrders(int page, int limit) {
        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<UUID> orderIds = orderRepository.findOrderIds(pageable);
        List<Order> ordersWithOrderItems = orderRepository.findOrderAll(orderIds.getContent());


        List<OrderResponse> resp = ordersWithOrderItems.stream().map(orderMapper::toResponse)
                .toList();

        return new PageImpl<>(resp, pageable, orderIds.getTotalElements());
    }
}
