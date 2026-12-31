package com.emrekiziltoprak.courier.orderservice.metrics;

import com.emrekiziltoprak.courier.contract.event.order.OrderCreated;
import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;
import com.emrekiziltoprak.courier.orderservice.event.OrderStatusChanged;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

@Component
public class OrderMetrics {

    private final Counter orderCreatedCounter;
    private final Map<OrderStatus, Counter> statusCounters = new EnumMap<>(OrderStatus.class);

    public OrderMetrics(MeterRegistry meterRegistry) {
        this.orderCreatedCounter = Counter.builder("order")
                .description("Orders by event")
                .tag("event", "created")
                .register(meterRegistry);

        for (OrderStatus status : OrderStatus.values()) {
            if (status != OrderStatus.PENDING) {
                statusCounters.put(status, Counter.builder("order")
                        .description("Orders by event")
                        .tag("event", status.name().toLowerCase(Locale.ROOT))
                        .register(meterRegistry));
            }
        }
    }

    @TransactionalEventListener
    public void on(OrderCreated event) {
        orderCreatedCounter.increment();
    }

    @TransactionalEventListener
    public void on(OrderStatusChanged event) {
        statusCounters.get(event.status()).increment();
    }
}