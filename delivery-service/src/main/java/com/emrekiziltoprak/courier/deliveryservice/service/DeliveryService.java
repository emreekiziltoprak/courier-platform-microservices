package com.emrekiziltoprak.courier.deliveryservice.service;

import com.emrekiziltoprak.courier.contract.command.delivery.AssignDelivery;
import com.emrekiziltoprak.courier.contract.command.delivery.CancelDelivery;
import com.emrekiziltoprak.courier.deliveryservice.exception.DeliveryNotFoundException;
import com.emrekiziltoprak.courier.deliveryservice.mapper.DeliveryMapper;
import com.emrekiziltoprak.courier.deliveryservice.model.DeliveryResponse;
import com.emrekiziltoprak.courier.deliveryservice.repository.DeliveryRepository;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DeliveryService {

    private final DeliveryRepository repository;
    private final DeliveryMapper mapper;
    private final OutboxWriter outboxWriter;

    @Transactional
    public void assign(AssignDelivery command) {
        Objects.requireNonNull(command, "command cant be null");
        throw new UnsupportedOperationException("assign is not implemented yet");
    }

    @Transactional
    public void cancel(CancelDelivery command) {
        Objects.requireNonNull(command, "command cant be null");
        throw new UnsupportedOperationException("cancel is not implemented yet");
    }

    @Transactional
    public void pickUp(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        throw new UnsupportedOperationException("pickUp is not implemented yet");
    }

    @Transactional
    public void deliver(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        throw new UnsupportedOperationException("deliver is not implemented yet");
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDelivery(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        return repository.findById(deliveryId)
                .map(mapper::toResponse)
                .orElseThrow(() -> new DeliveryNotFoundException(deliveryId));
    }
}
