package com.emrekiziltoprak.courier.deliveryservice.service;

import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.delivery.AssignDelivery;
import com.emrekiziltoprak.courier.contract.command.delivery.CancelDelivery;
import com.emrekiziltoprak.courier.contract.event.Delivered;
import com.emrekiziltoprak.courier.contract.event.PickedUp;
import com.emrekiziltoprak.courier.contract.event.delivery.DeliveryAssigned;
import com.emrekiziltoprak.courier.deliveryservice.exception.DeliveryConflictException;
import com.emrekiziltoprak.courier.deliveryservice.exception.DeliveryNotFoundException;
import com.emrekiziltoprak.courier.deliveryservice.exception.StaleDeliveryTransitionException;
import com.emrekiziltoprak.courier.deliveryservice.mapper.DeliveryMapper;
import com.emrekiziltoprak.courier.deliveryservice.model.Delivery;
import com.emrekiziltoprak.courier.deliveryservice.model.DeliveryResponse;
import com.emrekiziltoprak.courier.deliveryservice.repository.DeliveryRepository;
import com.emrekiziltoprak.courier.domain.TransitionResult;
import com.emrekiziltoprak.courier.outbox.OutboxWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeliveryService {

    private final DeliveryRepository repository;
    private final DeliveryMapper mapper;
    private final OutboxWriter outboxWriter;

    @Transactional
    public void assign(AssignDelivery command) {
        Objects.requireNonNull(command, "command cant be null");

        Optional<Delivery> delivery = repository.findByOrderId(command.orderId());

        if (delivery.isPresent()) {
            log.debug("Delivery is already assigned for orderId: {} returning", command.orderId());
            return;
        }
        Delivery deliveryToSave = Delivery.assign(command.orderId(), command.courierId(), command.pickupLocation(), command.dropoffLocation());
        repository.save(deliveryToSave);
        outboxWriter.writeToDB("Delivery", Topics.DELIVERY_EVENTS, new DeliveryAssigned(command.orderId(), deliveryToSave.getId()));

    }

    @Transactional
    public void cancel(CancelDelivery command) {
        Objects.requireNonNull(command, "command cant be null");
        throw new UnsupportedOperationException("cancel is not implemented yet");
    }

    @Transactional
    public void pickUp(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        Optional<Delivery> delivery = repository.findById(deliveryId);

        if (delivery.isEmpty()) {
            throw new DeliveryNotFoundException(deliveryId);
        }

        Instant pickedUpAt = Instant.now();
        TransitionResult result = delivery.get().markPickedUp(pickedUpAt);

        switch (result) {
            case TransitionResult.Applied applied -> {
                PickedUp pickedUpEvent = new PickedUp(delivery.get().getOrderId(),
                        deliveryId, delivery.get().getCourierId(), pickedUpAt);
                outboxWriter.writeToDB("Delivery", Topics.DELIVERY_EVENTS, pickedUpEvent);
            }
            case TransitionResult.Idempotent idempotent -> {
                log.debug("Delivery {} already picked up", deliveryId);
            }
            case TransitionResult.Stale stale -> {
                throw new StaleDeliveryTransitionException(stale.reason());
            }
            case TransitionResult.Conflict conflict -> {
                throw new DeliveryConflictException(conflict.details());
            }
        }

    }

    @Transactional
    public void deliver(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        Optional<Delivery> delivery = repository.findById(deliveryId);

        if (delivery.isEmpty()) {
            throw new DeliveryNotFoundException(deliveryId);
        } else {
            TransitionResult result = delivery.get().markDelivered(Instant.now());

            switch (result) {
                case TransitionResult.Applied applied -> {
                    Delivered deliveredEvent = new Delivered(delivery.get().getOrderId(), delivery.get().getId(),
                            delivery.get().getCourierId(), delivery.get().getDeliveredAt());
                    
                    outboxWriter.writeToDB("Delivery", Topics.DELIVERY_EVENTS, deliveredEvent);
                }


                case TransitionResult.Stale stale -> {
                    throw new StaleDeliveryTransitionException(stale.reason());
                }
                default -> throw new IllegalStateException("Unexpected value: " + result);
            }
        }
    }

    @Transactional(readOnly = true)
    public Page<DeliveryResponse> getDeliveries(int page, int limit) {
        Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));
        return repository.findAll(pageable).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public DeliveryResponse getDelivery(UUID deliveryId) {
        Objects.requireNonNull(deliveryId, "deliveryId cant be null");
        return repository.findById(deliveryId).map(mapper::toResponse).orElseThrow(() -> new DeliveryNotFoundException(deliveryId));
    }
}
