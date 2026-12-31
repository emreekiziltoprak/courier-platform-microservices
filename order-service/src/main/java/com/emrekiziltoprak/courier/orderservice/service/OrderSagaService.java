package com.emrekiziltoprak.courier.orderservice.service;

import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.courier.AssignCourier;
import com.emrekiziltoprak.courier.contract.command.courier.ReleaseCourier;
import com.emrekiziltoprak.courier.contract.command.delivery.AssignDelivery;
import com.emrekiziltoprak.courier.contract.command.inventory.ReleaseStock;
import com.emrekiziltoprak.courier.contract.command.payment.AuthorizePayment;
import com.emrekiziltoprak.courier.contract.command.payment.CancelPayment;
import com.emrekiziltoprak.courier.contract.command.payment.CapturePayment;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.contract.event.PickedUp;
import com.emrekiziltoprak.courier.contract.event.delivery.DeliveryAssigned;
import com.emrekiziltoprak.courier.contract.payment.Amount;
import com.emrekiziltoprak.courier.orderservice.entity.Order;
import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;
import com.emrekiziltoprak.courier.orderservice.event.OrderStatusChanged;
import com.emrekiziltoprak.courier.domain.TransitionResult;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

/*
orchestrates Order Saga: stock reservation, courier assignment, authorize payment
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderSagaService {

    private final OrderRepository orderRepository;
    private final OutboxWriter outboxWriter;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${order.courier-wait:5m}")
    private final Duration courierWait;

    @Transactional
    public void onStockReserved(UUID orderId) {
        apply(orderId, Order::markStockReserved, order -> outboxWriter.writeToDB("Payment", Topics.PAYMENT_COMMANDS, new AuthorizePayment(order.getId().toString(), order.getId(), order.getCustomerId(), order.getTotal())));
    }

    /*
    when payment is authorized, courier timeout now+5min is added to Order entity
     */
    @Transactional
    public void onPaymentAuthorized(UUID orderId) {
        apply(orderId, order -> order.markPaymentAuthorized(Instant.now().plus(courierWait)), order -> outboxWriter.writeToDB("Courier", Topics.COURIER_COMMANDS, new AssignCourier(order.getId(), order.getPickup(), order.getDropoff())));
    }


    @Transactional
    public void onPaymentCaptured(UUID orderId) {
        apply(orderId, order -> order.markPaymentCaptured(Instant.now()), order -> {
                }
        );
    }

    @Transactional
    public void onCourierAssigned(UUID orderId, UUID courierId) {
        apply(orderId, order -> order.assignCourier(courierId), order -> {
            //TODO:: AssignDelivery(courierId, pickup, dropoff)
            outboxWriter.writeToDB("Delivery", Topics.DELIVERY_COMMANDS, new AssignDelivery(order.getId(), order.getCourierId(), order.getPickup(), order.getDropoff()));
        });
    }

    @Transactional
    public void onDeliveryAssigned(DeliveryAssigned event) {
        apply(event.orderId(), order -> order.assignDelivery(event.deliveryId()), order -> {
        });
    }

    /*
    cancel order on courier timeout when Payment is in Authorized status
     */
    @Transactional
    public void expireCourierWait(UUID orderId) {
        apply(orderId, order -> order.expireCourierWait(Instant.now()), order -> {
            outboxWriter.writeToDB("Courier", Topics.COURIER_COMMANDS, new ReleaseCourier(order.getId()));
            outboxWriter.writeToDB("Payment", Topics.PAYMENT_COMMANDS, new CancelPayment(order.getId()));
            outboxWriter.writeToDB("Inventory", Topics.INVENTORY_COMMANDS, new ReleaseStock(order.getId()));
        });
    }

    @Transactional
    public void onDeliver(Delivered event) {
        apply(event.orderId(), order -> order.markCompleted(event.deliveredAt()), order -> {
        });
    }

    @Transactional
    public void onPickedUp(PickedUp event) {
        apply(event.orderId(), order -> order.markPickedUp(), order -> {
            CapturePayment capturePayment = new CapturePayment(event.orderId(), order.getTotal());
            outboxWriter.writeToDB("Payment", Topics.PAYMENT_COMMANDS, capturePayment);
        });
    }

    @Transactional
    public void onStockRelease(UUID uuid) {
        apply(uuid, Order::markStockReleased, order -> {
            order.cancelIfAllReleased();
        });
    }
    @Transactional
    public void onPaymentCancel(UUID uuid) {
        apply(uuid, Order::markPaymentCancelled, order -> {
            order.cancelIfAllReleased();
        });
    }
    @Transactional
    public void onReleaseCourier(UUID uuid) {
        apply(uuid, Order::markCourierReleased, order -> {
            order.cancelIfAllReleased();
        });
    }

    private void apply(UUID orderId, Function<Order, TransitionResult> transition, Consumer<Order> onApplied) {
        Objects.requireNonNull(orderId, "orderId cant be null");
        Order order = orderRepository.findById(orderId).orElse(null);
        if (order == null) {
            log.warn("Order {} not found, ignoring", orderId);
            return;
        }

        OrderStatus before = order.getStatus();
        switch (transition.apply(order)) {
            case TransitionResult.Applied applied -> {
                onApplied.accept(order);
                if (order.getStatus() != before) {
                    eventPublisher.publishEvent(new OrderStatusChanged(orderId, order.getStatus()));
                }
            }
            case TransitionResult.Idempotent idempotent -> log.debug("Order {} already handled", orderId);
            case TransitionResult.Stale stale -> log.info("Order {} ignored: {}", orderId, stale.reason());
            case TransitionResult.Conflict conflict -> log.warn("Order {} conflict: {}", orderId, conflict.details());
        }
    }

}
