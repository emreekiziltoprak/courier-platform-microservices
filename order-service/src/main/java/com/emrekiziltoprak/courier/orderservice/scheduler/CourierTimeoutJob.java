package com.emrekiziltoprak.courier.orderservice.scheduler;

import com.emrekiziltoprak.courier.orderservice.entity.OrderStatus;
import com.emrekiziltoprak.courier.orderservice.repository.OrderRepository;
import com.emrekiziltoprak.courier.orderservice.service.OrderSagaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class CourierTimeoutJob {

    private final OrderRepository orderRepository;
    private final OrderSagaService saga;

    @Scheduled(fixedDelayString = "${order.courier-wait-check-ms:30000}")
    public void cancelOrdersWithoutCourier() {
        //compare now with the courierDeadline column
        for (UUID orderId : orderRepository.findIdsWithExpiredCourierDeadline(
                OrderStatus.PAYMENT_AUTHORIZED, Instant.now())) {
            try {
                saga.expireCourierWait(orderId);
            } catch (RuntimeException exception) {
                log.warn("Could not expire courier wait of order {}, will retry", orderId, exception);
            }
        }
    }
}
