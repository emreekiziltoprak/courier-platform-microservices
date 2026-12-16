package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
import com.emrekiziltoprak.courier.contract.command.courier.ReleaseCourier;
import com.emrekiziltoprak.courier.contract.command.inventory.ReleaseStock;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CancelPayment;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.domain.TransitionResult;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderSagaService {

    private final OrderRepository orderRepository;
    private final OutboxWriter outboxWriter;

    @Value("${order.courier-wait:5m}")
    private final Duration courierWait;

    @Transactional
    public void onStockReserved(UUID orderId) {
        apply(orderId, Order::markStockReserved, order -> outboxWriter.writeToDB("Payment", Topics.PAYMENT_COMMANDS,
                new AuthorizePayment(order.getId().toString(), order.getId(), order.getCustomerId(), order.getTotal())));
    }

    @Transactional
    public void onPaymentAuthorized(UUID orderId) {
        apply(orderId, order -> order.markPaymentAuthorized(Instant.now().plus(courierWait)),
                order -> outboxWriter.writeToDB("Courier", Topics.COURIER_COMMANDS,
                        new AssignCourier(order.getId(), order.getPickup(), order.getDropoff())));
    }

    @Transactional
    public void onCourierAssigned(UUID orderId, UUID courierId) {
        apply(orderId, order -> order.assignCourier(courierId), order -> {
        });
    }

    @Transactional
    public void expireCourierWait(UUID orderId) {
        apply(orderId, order -> order.expireCourierWait(Instant.now()), order -> {
            outboxWriter.writeToDB("Courier", Topics.COURIER_COMMANDS, new ReleaseCourier(order.getId()));
            outboxWriter.writeToDB("Payment", Topics.PAYMENT_COMMANDS, new CancelPayment(order.getId()));
            outboxWriter.writeToDB("Inventory", Topics.INVENTORY_COMMANDS, new ReleaseStock(order.getId()));
        });
    }

    private void apply(UUID orderId, Function<Order, TransitionResult> transition, Consumer<Order> onApplied) {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("Order {} not found, ignoring", orderId);
            return;
        }

        switch (transition.apply(order)) {
            case TransitionResult.Applied applied -> onApplied.accept(order);
            case TransitionResult.Idempotent idempotent -> log.debug("Order {} already handled", orderId);
            case TransitionResult.Stale stale -> log.info("Order {} ignored: {}", orderId, stale.reason());
            case TransitionResult.Conflict conflict -> log.warn("Order {} conflict: {}", orderId, conflict.details());
        }
    }
}
