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
import com.emrekiziltoprak.courier.outbox.OutboxMessage;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final PriceCalculator priceCalculator;
    private final OrderMapper orderMapper;
    private final ObjectMapper objectMapper;
    private final OutboxWriter outboxWriter;

    //doesnt matter now event or command
    private OutboxMessage toOutboxMessage(Message message) {
        //get annotation info
        MessageType type = message.getClass().getAnnotation(MessageType.class);
        //instantiate headers
        MessageHeaders headers = new MessageHeaders(
                UUID.randomUUID(), Instant.now(), "order-service", message.orderId(), type.version(), type.name());
        //create envelope as string
        String payload = objectMapper.writeValueAsString(new Envelope<>(headers, message));

        return new OutboxMessage("Order", message.orderId().toString(), type.name(), payload,
                topicFor(message));
    }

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
        outboxWriter.writeToDB(toOutboxMessage(new ReserveStock(orderMapper.toStockItems(items), order.getId())));
        return orderMapper.toResponse(orderRepository.save(order));
    }
}
