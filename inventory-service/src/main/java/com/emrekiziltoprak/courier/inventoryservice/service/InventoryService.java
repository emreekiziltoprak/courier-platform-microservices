package com.emrekiziltoprak.courier.inventoryservice.service;

import com.emrekiziltoprak.courier.contract.Envelope;
import com.emrekiziltoprak.courier.contract.MessageHeaders;
import com.emrekiziltoprak.courier.contract.MessageType;
import com.emrekiziltoprak.courier.contract.Topics;
import com.emrekiziltoprak.courier.contract.command.inventory.ReserveStock;
import com.emrekiziltoprak.courier.contract.event.Event;
import com.emrekiziltoprak.courier.contract.event.stock.OutOfStock;
import com.emrekiziltoprak.courier.contract.event.stock.StockReserved;
import com.emrekiziltoprak.courier.contract.inventory.StockItem;
import com.emrekiziltoprak.courier.inventoryservice.entity.Stock;
import com.emrekiziltoprak.courier.inventoryservice.entity.StockReservation;
import com.emrekiziltoprak.courier.inventoryservice.mapper.InventoryMapper;
import com.emrekiziltoprak.courier.inventoryservice.messaging.InventoryEventPublisher;
import com.emrekiziltoprak.courier.inventoryservice.repository.InventoryRepository;
import com.emrekiziltoprak.courier.inventoryservice.repository.StockReservationRepository;
import com.emrekiziltoprak.courier.outbox.OutboxMessage;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryRepository repository;
    private final InventoryMapper inventoryMapper;
    private final StockReservationRepository stockReservationRepository;
    private final ObjectMapper objectMapper;
    private final InventoryEventPublisher eventPublisher;

    private OutboxMessage toOutboxMessage(Event event) {
        //get annotation info
        MessageType type = event.getClass().getAnnotation(MessageType.class);
        //instantiate headers
        MessageHeaders headers = new MessageHeaders(UUID.randomUUID(), Instant.now(), "inventory-service", event.orderId(), type.version(), type.name());
        //create envelope as string
        String payload = objectMapper.writeValueAsString(new Envelope<>(headers, event));
        return new OutboxMessage("StockReservation", event.orderId().toString(), type.name(), payload, Topics.INVENTORY_EVENTS);
    }

    // Works for each item with different product IDs
    @Transactional
    public void reserveStock(ReserveStock cmd) {
        // TODO: Implement stock reservation
        UUID orderId = cmd.orderId();
        StockReservation stockReservation = null;
        // Different items with different product IDs
        List<StockItem> items = cmd.items();

        //stock empty control at first
        for (StockItem item : items) {
            Optional<Stock> stock = repository.findByProductIdAndAvailableGreaterThanEqual(item.productId(), item.quantity());
            if (stock.isEmpty()) {
                eventPublisher.publishEvent(toOutboxMessage(new OutOfStock(orderId)));
                return;
            }
        }

        for (StockItem item : items) {
            Optional<Stock> stock = repository.findByProductIdAndAvailableGreaterThanEqual(item.productId(), item.quantity());

            stockReservation = StockReservation.of(orderId, item.productId(), item.quantity());

            stock.get().reserve(item.quantity());

            stockReservationRepository.save(stockReservation);

        }
        eventPublisher.publishEvent(toOutboxMessage(new StockReserved(orderId)));
    }
}
